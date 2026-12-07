package br.gov.es.openpmo.service.painel;

import br.gov.es.openpmo.exception.RegistroNaoEncontradoException;
import br.gov.es.openpmo.repository.painel.PainelRepository;
import br.gov.es.openpmo.service.properties.dynamicselection.DynamicSelectionProvider;
import br.gov.es.openpmo.service.properties.dynamicselection.DynamicSelectionProviderRegistry;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Regras do Painel Estrategico (SD #10795-#10798) com fatos simulados da carteira. */
public class PainelServiceTest {

  private static final LocalDate POSICAO = LocalDate.of(2026, 11, 6);
  private static final String PLANO = "Plano Estratégico do Estado da Paraíba 2027-2047";
  private static final long PLANO_ID = 68L;
  private static final long PLANO_TESTE_ID = 430L;

  private PainelRepository repository;
  private PainelService service;
  private DynamicSelectionProviderRegistry registry;

  private static Map<String, Object> m(final Object... kv) {
    final Map<String, Object> m = new HashMap<>();
    for (int i = 0; i < kv.length; i += 2) {
      m.put((String) kv[i], kv[i + 1]);
    }
    return m;
  }

  private static Map<String, Object> prop(final String n, final String v) {
    return m("n", n, "v", v, "bruto", v);
  }

  private static Map<String, Object> projeto(final long id, final String nome, final long areaId, final String objetivos, final String instituicao) {
    return projeto(id, nome, areaId, objetivos, instituicao, "PELP 2047", PLANO);
  }

  private static Map<String, Object> projeto(final long id, final String nome, final long areaId, final String objetivos,
                                             final String instituicao, final String plano, final String planoNomeCompleto) {
    final List<Map<String, Object>> props = new ArrayList<>();
    props.add(prop("situação", "Execução"));
    props.add(prop("objetivo(s) estratégico(s) associado(s)", objetivos));
    props.add(prop("objetivos", "Texto livre da justificativa, nao e o PELP"));
    props.add(prop("unidade gestora", instituicao));
    return m("id", id, "nome", nome, "areaId", areaId, "area", "Área " + areaId, "planoId", plano.startsWith("PELP 47") ? PLANO_TESTE_ID : PLANO_ID,
      "plano", plano, "planoNomeCompleto", planoNomeCompleto, "props", props,
      "partes", List.of(m("nome", "Ana", "papel", "gerente", "organizacao", false)));
  }

  private static Map<String, Object> entrega(final long projeto, final long id, final String tipo, final String situacao,
                                             final String termino, final Long local) {
    final List<Map<String, Object>> props = new ArrayList<>();
    props.add(m("n", "tipo", "v", tipo));
    props.add(m("n", "situação", "v", situacao));
    if (local != null) {
      props.add(m("n", "local da entrega", "sel", "Cidade " + local, "selId", local, "selTipo", "CITY"));
    }
    return m("projetoId", projeto, "id", id, "nome", "Entrega " + id, "termino", termino, "props", props, "gerentes", List.of());
  }

  private static Map<String, Object> mes(final long entrega, final int anomes, final double estimado, final double planejado, final double realizado) {
    return m("entregaId", entrega, "anomes", anomes, "fisicoPlanejado", 1.0, "fisicoRealizado", realizado > 0 ? 1.0 : 0.0,
      "fisicoEstimado", 1.0, "consumos", List.of(m("uoCodigo", 21101, "uo", "SEPLAG", "estimado", estimado, "planejado", planejado, "realizado", realizado)));
  }

  private static Map<String, Object> marco(final long projeto, final long id, final String data, final boolean concluido, final Long entrega) {
    return m("projetoId", projeto, "id", id, "nome", "Marco " + id, "tipo", "Obra", "data", data, "dataLinhaBase", data,
      "concluido", concluido, "cancelado", false, "entregaId", entrega);
  }

  @Before
  public void setUp() {
    this.repository = mock(PainelRepository.class);
    when(this.repository.projetos()).thenReturn(List.of(
      projeto(1, "Alfa", 10, "OBJ01", "SEPLAG"),
      projeto(2, "Beta", 20, "OBJ02,OBJ03", "DOCAS"),
      projeto(3, "Gama", 10, "", "SEPLAG"),
      // plano de teste (SD #10892): mesma carteira no banco, mas fora do painel
      projeto(4, "Teste", 433, "OBJ04", "SETDE", "PELP 47 teste*", PLANO + "*")));
    when(this.repository.areas()).thenReturn(List.of(
      m("id", 10L, "nome", "Paraíba Sustentável", "plano", "PELP 2047", "planoNomeCompleto", PLANO, "codigo", "paraiba-sustentavel"),
      m("id", 20L, "nome", "Paraíba Inclusiva", "plano", "PELP 2047", "planoNomeCompleto", PLANO, "codigo", "paraiba-inclusiva"),
      m("id", 30L, "nome", "Paraíba Inovadora", "plano", "PELP 2047", "planoNomeCompleto", PLANO, "codigo", "paraiba-inovadora"),
      m("id", 40L, "nome", "Paraíba Feita por Paraibanos", "plano", "PELP 2047", "planoNomeCompleto", PLANO, "codigo", "paraiba-feita-por-paraibanos"),
      m("id", 433L, "nome", "área 1", "plano", "PELP 47 teste*", "planoNomeCompleto", "PELP 47 teste*")));
    when(this.repository.organizacoes()).thenReturn(List.of(
      m("nome", "SEPLAG"), m("nome", "DOCAS"), m("nome", "BNDES"), m("nome", "Secretaria de Educação"), m("nome", "DER")));
    when(this.repository.entregas(anyCollection(), anyCollection())).thenReturn(List.of(
      entrega(1, 11, "Obra", "Concluída", "2026-08-31", (Long) 101L),
      entrega(1, 12, "Serviço", "Em execução", "2026-10-31", 101L),
      entrega(2, 21, "Obra", "Planejamento", "2026-12-15", 102L),
      entrega(3, 31, "Norma", "Cancelada", "2026-09-30", null)));
    when(this.repository.custos(anyCollection(), anyCollection())).thenReturn(List.of(
      mes(11, 202608, 100, 120, 130),
      mes(12, 202611, 50, 50, 10),
      mes(12, 202612, 50, 60, 0),
      mes(21, 202701, 200, 200, 0)));
    when(this.repository.marcos(anyCollection(), anyCollection())).thenReturn(List.of(
      marco(1, 101, "2026-07-01", true, 11L),
      marco(1, 102, "2026-10-01", false, 12L),
      marco(2, 201, "2026-06-01", true, 21L),
      marco(2, 202, "2027-01-01", false, 21L),
      marco(3, 301, "2027-03-01", false, null)));
    when(this.repository.indicadores(anyLong(), anyCollection())).thenReturn(List.of());
    when(this.repository.riscos(anyLong(), anyCollection())).thenReturn(List.of());
    when(this.repository.ocorrencias(anyLong(), anyCollection())).thenReturn(List.of());
    final DynamicSelectionProviderRegistry registry = mock(DynamicSelectionProviderRegistry.class);
    final DynamicSelectionProvider provider = mock(DynamicSelectionProvider.class);
    when(registry.get("pelp.objetivo")).thenReturn(provider);
    when(provider.resolve(anyList())).thenReturn(List.of(new DynamicSelectionProvider.Option("OBJ01", "Objetivo um", null)));
    final List<DynamicSelectionProvider.Option> objetivos = new ArrayList<>();
    objetivos.add(new DynamicSelectionProvider.Option("NA", "Não se aplica", null));
    for (int i = 19; i >= 1; i--) {
      final String cod = String.format("OBJ%02d", i);
      // pai = area do objetivo na lista pelp.objetivo (lista pelp.area), como na migracao V002
      final String area = i <= 4 ? "paraiba-sustentavel" : i <= 10 ? "paraiba-inclusiva" : i <= 17 ? "paraiba-inovadora" : "paraiba-feita-por-paraibanos";
      objetivos.add(new DynamicSelectionProvider.Option(cod, "Nome completo do objetivo " + cod + ", sem corte no texto", area));
    }
    when(provider.options(anyList())).thenReturn(objetivos);
    // nome configurado com caixa e espacos diferentes do cadastro: compara normalizado
    this.registry = registry;
    this.service = new PainelService(this.repository, registry, "  plano estrategico do estado da paraiba 2027-2047 ");
  }

  private static PainelFiltro filtro(final String horizonte) {
    return PainelFiltro.de(null, null, null, null, horizonte, POSICAO, null, null, null);
  }

  @SuppressWarnings("unchecked")
  private static <T> T get(final Map<String, Object> m, final String... caminho) {
    Object atual = m;
    for (final String c : caminho) {
      atual = ((Map<String, Object>) atual).get(c);
    }
    return (T) atual;
  }

  @Test
  public void carteiraContaEntregasEMarcosComAtrasos() {
    final Map<String, Object> r = this.service.carteira(filtro(null));
    assertEquals(3, (int) get(r, "projetosNaCarteira", "totalProjetos"));
    assertEquals(1L, (long) get(r, "entregas", "concluidas"));
    // 12 venceu em 31/10 e nao concluiu; 31 esta cancelada e nao conta como atrasada
    assertEquals(1L, (long) get(r, "entregas", "atrasadas"));
    assertEquals(1L, (long) get(r, "marcosCriticos", "atrasados"));
  }

  @Test
  public void horizonteAteHojeCortaEstimadoEReprogramadoMasNaoORealizado() {
    final Map<String, Object> ateHoje = this.service.carteira(filtro("ATE_HOJE"));
    assertEquals(new BigDecimal("150.00"), get(ateHoje, "financeiro", "estimado"));
    assertEquals(new BigDecimal("170.00"), get(ateHoje, "financeiro", "reprogramado"));
    assertEquals(new BigDecimal("140.00"), get(ateHoje, "financeiro", "realizado"));
    final Map<String, Object> total = this.service.carteira(filtro("TOTAL"));
    assertEquals(new BigDecimal("400.00"), get(total, "financeiro", "estimado"));
    assertEquals(new BigDecimal("430.00"), get(total, "financeiro", "reprogramado"));
    assertEquals(new BigDecimal("140.00"), get(total, "financeiro", "realizado"));
  }

  @Test
  public void filtrosSaoCumulativos() {
    final PainelFiltro f = PainelFiltro.de("10", "OBJ01", null, "seplag", null, POSICAO, null, null, null);
    final Map<String, Object> r = this.service.carteira(f);
    assertEquals(1, (int) get(r, "projetosNaCarteira", "totalProjetos"));
  }

  @Test
  public void indiceDeCumprimentoComFaixasEProjetoForaDoUniverso() {
    final Map<String, Object> r = this.service.executivoOndeAtuar(filtro(null));
    // Alfa: 1 de 2 vencidos (50%) critico; Beta: 1 de 1 (100%) no prazo; Gama: nenhum marco vencido
    assertEquals(1L, (long) get(r, "indiceCumprimento", "critico"));
    assertEquals(1L, (long) get(r, "indiceCumprimento", "noPrazo"));
    assertEquals(1L, (long) get(r, "indiceCumprimento", "foraDoUniverso"));
    final List<Map<String, Object>> projetos = get(r, "projetos");
    assertEquals(2, projetos.size());
    assertEquals("Alfa", projetos.get(0).get("nome"));
    assertEquals("CRITICO", projetos.get(0).get("faixa"));
  }

  @Test
  public void entregasConcluidasNoPeriodoEProximosDias() {
    final PainelFiltro periodo = PainelFiltro.de(null, null, null, null, null, POSICAO,
      LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), "CONCLUIDAS");
    final Map<String, Object> r = this.service.executivoEntregas(periodo);
    assertEquals(1, (int) get(r, "concluidasNoPeriodo", "concluidas"));
    final PainelFiltro proximos = PainelFiltro.de(null, null, null, null, null, POSICAO, null, null, "PROXIMOS_DIAS");
    final List<Map<String, Object>> projetos = get(this.service.executivoEntregas(proximos), "projetos");
    assertEquals(1, projetos.size());
    assertEquals("Beta", projetos.get(0).get("nome"));
    assertEquals(LocalDate.of(2026, 12, 15), projetos.get(0).get("dataProximaEntrega"));
  }

  @Test
  public void visaoPorProjetoTrazIndiceIgualAoOndeAtuarEObjetivoResolvido() {
    final Map<String, Object> r = this.service.projeto(1L, filtro(null));
    assertEquals(new BigDecimal("50.00"), get(r, "indiceCumprimento", "indice"));
    assertEquals(1, (int) get(r, "posicaoNaCarteira", "indice"));
    final List<Map<String, Object>> objetivos = get(r, "alinhamento", "objetivos");
    assertEquals("Objetivo um", objetivos.get(0).get("nome"));
    final List<Map<String, Object>> entregas = get(r, "entregasEMarcos");
    assertTrue((Boolean) entregas.get(1).get("atrasada"));
  }

  @Test(expected = RegistroNaoEncontradoException.class)
  public void projetoForaDoEscopoE404() {
    this.service.projeto(999L, filtro(null));
  }

  // ------------------------------------------------------------------ SD #10892

  @Test
  public void indicadorTrazUnidadeComoSiglaENullSemUnidade() {
    when(this.repository.indicadores(eq(1L), anyCollection())).thenReturn(List.of(
      m("id", 597L, "nome", "Número de sistemas implantados", "unidade", "Un", "periodos", List.of()),
      m("id", 598L, "nome", "Escolas adequadas", "unidade", "Percentual (%)", "periodos", List.of()),
      m("id", 599L, "nome", "Sem unidade", "unidade", "--", "periodos", List.of()),
      m("id", 600L, "nome", "Unidade vazia", "periodos", List.of())));
    final List<Map<String, Object>> lista = get(this.service.projeto(1L, filtro(null)), "indicadores", "lista");
    assertEquals("Un", lista.get(0).get("unidade"));
    assertEquals("%", lista.get(1).get("unidade"));
    assertNull(lista.get(2).get("unidade"));
    assertNull(lista.get(3).get("unidade"));
    assertEquals("Número de sistemas implantados", lista.get(0).get("nome"));
  }

  @Test
  public void siglaDaUnidade() {
    assertEquals("m", PainelService.sigla("Metros (m)"));
    assertEquals("R$ mi", PainelService.sigla("R$ mi"));
    assertNull(PainelService.sigla("  "));
    assertNull(PainelService.sigla(null));
  }

  @Test
  public void projetoDePlanoDeTesteFicaForaDoPainel() {
    final Map<String, Object> carteira = this.service.carteira(filtro(null));
    assertEquals(3, (int) get(carteira, "projetosNaCarteira", "totalProjetos"));
    final List<Map<String, Object>> porArea = get(carteira, "projetosNaCarteira", "porArea");
    assertTrue(porArea.stream().noneMatch(a -> Long.valueOf(433L).equals(a.get("areaId"))));
    // as 4 areas do plano sempre aparecem no card, com zero nas vazias
    assertEquals(4, porArea.size());
    assertEquals(2, porArea.get(0).get("projetos"));
    assertEquals(1, porArea.get(1).get("projetos"));
    assertEquals(0, porArea.get(2).get("projetos"));
    assertEquals("Paraíba Feita por Paraibanos", porArea.get(3).get("area"));
    final List<Map<String, Object>> projetos = get(this.service.filtros(filtro(null)), "projetos");
    assertTrue(projetos.stream().noneMatch(p -> Long.valueOf(4L).equals(p.get("id"))));
  }

  @Test(expected = RegistroNaoEncontradoException.class)
  public void projetoDePlanoDeTesteE404NaVisaoPorProjeto() {
    this.service.projeto(4L, filtro(null));
  }

  @Test
  public void filtrosTrazemCatalogoCompleto() {
    final Map<String, Object> r = this.service.filtros(filtro(null));
    final List<Map<String, Object>> areas = get(r, "areas");
    assertEquals(4, areas.size());
    assertEquals("Paraíba Sustentável", areas.get(0).get("nome"));
    assertEquals(40L, areas.get(3).get("id"));
    final List<Map<String, Object>> objetivos = get(r, "objetivos");
    assertEquals(19, objetivos.size());
    assertEquals("OBJ01", objetivos.get(0).get("codigo"));
    assertEquals("OBJ19", objetivos.get(18).get("codigo"));
    assertEquals("Nome completo do objetivo OBJ01, sem corte no texto", objetivos.get(0).get("nome"));
    final List<Map<String, Object>> instituicoes = get(r, "instituicoes");
    assertEquals(List.of("BNDES", "DER", "DOCAS", "Secretaria de Educação", "SEPLAG"),
      instituicoes.stream().map(i -> i.get("nome")).collect(java.util.stream.Collectors.toList()));
    final List<Map<String, Object>> projetos = get(r, "projetos");
    assertEquals(3, projetos.size());
  }

  @Test
  public void filtroSemProjetosRespondeZerado() {
    for (final PainelFiltro f : List.of(
      PainelFiltro.de("40", null, null, null, null, POSICAO, null, null, null),
      PainelFiltro.de(null, "OBJ19", null, null, null, POSICAO, null, null, null),
      PainelFiltro.de(null, null, null, "BNDES", null, POSICAO, null, null, null))) {
      final Map<String, Object> carteira = this.service.carteira(f);
      assertEquals(0, (int) get(carteira, "projetosNaCarteira", "totalProjetos"));
      assertEquals(0, ((List<?>) get(carteira, "projetos")).size());
      assertEquals(0, (int) get(this.service.executivoEntregas(f), "projetosNaCarteira", "totalProjetos"));
      assertEquals(0, ((List<?>) get(this.service.executivoOndeAtuar(f), "projetos")).size());
    }
  }

  @Test
  public void composicaoMantemListaOficialESomaValoresForaDela() {
    final Map<String, Object> r = this.service.carteira(filtro(null));
    final List<Map<String, Object>> porTipo = get(r, "composicaoEntregas", "porTipo");
    assertEquals("Obra", porTipo.get(0).get("tipo"));
    assertEquals(2L, porTipo.get(0).get("quantidade"));
    assertTrue(porTipo.stream().anyMatch(t -> "Norma".equals(t.get("tipo"))));
  }


  @Test
  public void itensDoProjetoSaoLidosSoNoPlanoOficial() {
    this.service.projeto(1L, filtro(null));
    final List<Long> oficial = List.of(PLANO_ID);
    verify(this.repository).entregas(anyCollection(), eq(oficial));
    verify(this.repository).marcos(anyCollection(), eq(oficial));
    verify(this.repository).custos(anyCollection(), eq(oficial));
    verify(this.repository).indicadores(1L, oficial);
    verify(this.repository).riscos(1L, oficial);
    verify(this.repository).ocorrencias(1L, oficial);
  }

  @Test
  public void carteiraLeItensSoDoPlanoOficial() {
    this.service.carteira(filtro(null));
    verify(this.repository).entregas(anyCollection(), eq(List.of(PLANO_ID)));
    verify(this.repository).marcos(anyCollection(), eq(List.of(PLANO_ID)));
  }

  @Test
  public void filtrosTrazemAreaDeCadaObjetivo() {
    final Map<String, Object> r = this.service.filtros(filtro(null));
    final List<Map<String, Object>> areas = get(r, "areas");
    final List<Object> idsDasAreas = areas.stream().map(a -> a.get("id")).collect(java.util.stream.Collectors.toList());
    final List<Map<String, Object>> objetivos = get(r, "objetivos");
    assertEquals(19, objetivos.size());
    for (final Map<String, Object> o : objetivos) {
      assertTrue(o.get("codigo") + " sem area valida", idsDasAreas.contains(o.get("areaId")));
      assertEquals(List.of("codigo", "nome", "areaId"), new ArrayList<>(o.keySet()));
    }
    // areas[] continua so com id e nome (o codigo da lista pelp.area e interno)
    areas.forEach(a -> assertEquals(List.of("id", "nome"), new ArrayList<>(a.keySet())));
    final Map<String, Object> porCodigo = new HashMap<>();
    objetivos.forEach(o -> porCodigo.put((String) o.get("codigo"), o.get("areaId")));
    assertEquals(10L, porCodigo.get("OBJ01"));
    assertEquals(10L, porCodigo.get("OBJ04"));
    assertEquals(20L, porCodigo.get("OBJ05"));
    assertEquals(20L, porCodigo.get("OBJ10"));
    assertEquals(30L, porCodigo.get("OBJ12"));
    assertEquals(30L, porCodigo.get("OBJ17"));
    assertEquals(40L, porCodigo.get("OBJ18"));
    assertEquals(40L, porCodigo.get("OBJ19"));
  }

  @Test
  public void objetivoSemVinculoNosDadosVemComAreaNull() {
    // area do plano sem a propriedade "Area de resultado (PELP)" e objetivo sem pai na lista
    when(this.repository.areas()).thenReturn(List.of(
      m("id", 10L, "nome", "Paraíba Sustentável", "plano", "PELP 2047", "planoNomeCompleto", PLANO),
      m("id", 30L, "nome", "Paraíba Inovadora", "plano", "PELP 2047", "planoNomeCompleto", PLANO, "codigo", "paraiba-inovadora")));
    final DynamicSelectionProvider provider = this.registry.get("pelp.objetivo");
    when(provider.options(anyList())).thenReturn(List.of(
      new DynamicSelectionProvider.Option("OBJ01", "Um", "paraiba-sustentavel"),
      new DynamicSelectionProvider.Option("OBJ12", "Doze", "paraiba-inovadora"),
      new DynamicSelectionProvider.Option("OBJ19", "Dezenove", null)));
    final List<Map<String, Object>> objetivos = get(this.service.filtros(filtro(null)), "objetivos");
    assertNull(objetivos.get(0).get("areaId"));
    assertTrue(objetivos.get(0).containsKey("areaId"));
    assertEquals(30L, objetivos.get(1).get("areaId"));
    assertNull(objetivos.get(2).get("areaId"));
  }

}
