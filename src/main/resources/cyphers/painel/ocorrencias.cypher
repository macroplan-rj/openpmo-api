// Ocorrencias do projeto e das entregas dele.
MATCH (w:Project) WHERE id(w) = $projeto
// So o projeto e os descendentes do plano oficial (SD #10957), como em entregas.cypher.
OPTIONAL MATCH p = (w)<-[:IS_IN*1..3]-(x:Workpack)
WHERE ALL(n IN nodes(p)[1..] WHERE size([(n)-[b:BELONGS_TO]->(pl:Plan) WHERE id(pl) IN $planos AND coalesce(b.linked, false) = false | b]) > 0)
WITH [w] + collect(DISTINCT x) AS nos
MATCH (o:Issue)-[:IS_REPORTED_FOR]->(y)
WHERE y IN nos
WITH DISTINCT o
RETURN id(o) AS id, o.name AS nome, o.description AS descricao, o.importance AS importancia, o.nature AS natureza,
       o.status AS status
