// Indicadores do projeto e das entregas dele, com as metas por periodo.
MATCH (w:Project) WHERE id(w) = $projeto
// So o projeto e os descendentes do plano oficial (SD #10957), como em entregas.cypher.
OPTIONAL MATCH p = (w)<-[:IS_IN*1..3]-(x:Workpack)
WHERE ALL(n IN nodes(p)[1..] WHERE size([(n)-[b:BELONGS_TO]->(pl:Plan) WHERE id(pl) IN $planos AND coalesce(b.linked, false) = false | b]) > 0)
WITH [w] + collect(DISTINCT x) AS nos
MATCH (i:Indicator)-[:RELATED_TO]->(y)
WHERE y IN nos
WITH DISTINCT i
OPTIONAL MATCH (g:PeriodGoal)-[:IS_DEFINED_FOR]->(i)
RETURN id(i) AS id, i.name AS nome, i.source AS fonte, i.description AS descricao, i.measure AS unidade,
       i.periodicity AS periodicidade, i.startDate AS inicio, i.endDate AS fim,
       collect(CASE WHEN g IS NULL THEN NULL ELSE {periodo: g.period, previsto: toFloat(g.expectedValue),
         realizado: toFloat(g.achievedValue), ultimaAtualizacao: g.lastUpdate} END) AS periodos
