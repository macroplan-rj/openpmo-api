// Organizacoes cadastradas no OpenPMO (catalogo do filtro de instituicao).
MATCH (o:Organization)
WHERE coalesce(o.deleted, false) = false AND o.name IS NOT NULL
RETURN DISTINCT o.name AS nome
