package br.gov.es.openpmo.service.workpack;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import br.gov.es.openpmo.exception.NegocioException;
import br.gov.es.openpmo.model.workpacks.Portfolio;
import br.gov.es.openpmo.model.workpacks.Workpack;
import br.gov.es.openpmo.repository.WorkpackRepository;
import br.gov.es.openpmo.service.journals.JournalDeleter;
import br.gov.es.openpmo.utils.ApplicationCacheUtil;
import br.gov.es.openpmo.utils.ApplicationMessage;
import java.util.Collections;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * SD #10895 — excluir um pacote cujos filhos ja foram excluidos (soft delete).
 *
 * A trava usa {@code hasActiveChildren}, que ignora filhos excluidos e apenas vinculados; a
 * colecao {@code children} da entidade traz todo IS_IN, inclusive os excluidos, e nao pode
 * mais decidir.
 */
public class WorkpackServiceDeleteTest {

  private WorkpackRepository workpackRepository;
  private WorkpackService service;

  private static Workpack pacoteComFilhoExcluido() {
    final Portfolio filho = new Portfolio();
    filho.setId(433L);
    filho.setDeleted(true);
    final Portfolio pacote = new Portfolio();
    pacote.setId(431L);
    pacote.setChildren(Collections.singleton(filho));
    return pacote;
  }

  @Before
  public void setUp() {
    this.workpackRepository = mock(WorkpackRepository.class);
    this.service = mock(WorkpackService.class, withSettings().defaultAnswer(CALLS_REAL_METHODS));
    ReflectionTestUtils.setField(this.service, "workpackRepository", this.workpackRepository);
    ReflectionTestUtils.setField(this.service, "journalDeleter", mock(JournalDeleter.class));
    ReflectionTestUtils.setField(this.service, "cacheUtil", mock(ApplicationCacheUtil.class));
  }

  @Test
  public void deveExcluirPacoteSemFilhosAtivos() {
    final Workpack pacote = pacoteComFilhoExcluido();
    when(this.workpackRepository.hasActiveChildren(431L)).thenReturn(false);

    this.service.delete(pacote);

    verify(this.workpackRepository).setWorkpackDeleted(431L);
  }

  @Test
  public void deveBloquearPacoteComFilhoAtivo() {
    final Workpack pacote = pacoteComFilhoExcluido();
    when(this.workpackRepository.hasActiveChildren(431L)).thenReturn(true);

    try {
      this.service.delete(pacote);
      fail("deveria bloquear a exclusao");
    } catch (final NegocioException erro) {
      assertEquals(ApplicationMessage.WORKPACK_DELETE_RELATIONSHIP_ERROR, erro.getMessage());
    }
    verify(this.workpackRepository, never()).setWorkpackDeleted(431L);
  }
}
