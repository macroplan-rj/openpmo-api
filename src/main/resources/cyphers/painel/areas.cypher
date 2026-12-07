// Areas de resultado: organizadores de primeiro nivel de cada plano (o servico escolhe o plano oficial).
// codigo: valor da propriedade "Area de resultado (PELP)" (lista pelp.area), que liga a area aos objetivos (SD #10958).
MATCH (o:Organizer)-[bt:BELONGS_TO]->(pl:Plan)
WHERE coalesce(o.deleted, false) = false AND coalesce(bt.linked, false) = false
  AND NOT (o)-[:IS_IN*1..4]->(:Organizer)
OPTIONAL MATCH (o)<-[:FEATURES]-(p:DynamicSelection)-[:IS_DRIVEN_BY]->(:DynamicSelectionModel {providerKey: 'pelp.area'})
WHERE coalesce(p.category, '') <> 'SNAPSHOT'
WITH o, pl, head(collect(p.value)) AS codigo
RETURN id(o) AS id, o.name AS nome, pl.name AS plano, pl.fullName AS planoNomeCompleto, codigo
ORDER BY id(o)
