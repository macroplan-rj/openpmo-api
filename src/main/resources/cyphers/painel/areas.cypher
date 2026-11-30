// Areas de resultado: organizadores de primeiro nivel de cada plano (o servico escolhe o plano oficial).
MATCH (o:Organizer)-[bt:BELONGS_TO]->(pl:Plan)
WHERE coalesce(o.deleted, false) = false AND coalesce(bt.linked, false) = false
  AND NOT (o)-[:IS_IN*1..4]->(:Organizer)
RETURN id(o) AS id, o.name AS nome, pl.name AS plano, pl.fullName AS planoNomeCompleto
ORDER BY id(o)
