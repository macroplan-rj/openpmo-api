package br.gov.es.openpmo.dto.organization;

import br.gov.es.openpmo.model.actors.OrganizationEnum;
import br.gov.es.openpmo.utils.ApplicationMessage;
import org.junit.BeforeClass;
import org.junit.Test;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** SD #10897: organizacao sem setor quebrava as listas filtradas por setor; a API passa a exigir o setor. */
public class OrganizationSectorValidationTest {

  private static Validator validator;

  @BeforeClass
  public static void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  private static OrganizationStoreDto store(final OrganizationEnum sector) {
    final OrganizationStoreDto dto = new OrganizationStoreDto();
    dto.setName("SEE");
    dto.setFullName("Secretaria de Estado da Educação");
    dto.setIdOffice(1L);
    dto.setSector(sector);
    return dto;
  }

  private static OrganizationUpdateDto update(final OrganizationEnum sector) {
    final OrganizationUpdateDto dto = new OrganizationUpdateDto();
    dto.setId(3149L);
    dto.setName("SEE");
    dto.setFullName("Secretaria de Estado da Educação");
    dto.setIdOffice(1L);
    dto.setSector(sector);
    return dto;
  }

  private static <T> Set<String> mensagens(final T dto) {
    return validator.validate(dto).stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
  }

  @Test
  public void cadastroSemSetorERecusado() {
    assertEquals(Set.of(ApplicationMessage.SECTOR_NOT_NULL), mensagens(store(null)));
  }

  @Test
  public void edicaoSemSetorERecusada() {
    assertEquals(Set.of(ApplicationMessage.SECTOR_NOT_NULL), mensagens(update(null)));
  }

  @Test
  public void comSetorPassa() {
    assertTrue(mensagens(store(OrganizationEnum.PUBLIC)).isEmpty());
    assertTrue(mensagens(update(OrganizationEnum.PRIVATE)).isEmpty());
  }

}
