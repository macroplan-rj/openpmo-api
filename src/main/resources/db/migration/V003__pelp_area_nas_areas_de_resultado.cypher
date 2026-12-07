// Area de resultado do PELP (lista pelp.area, V002) em cada organizador de area dos planos (SD #10958).
// Cria a propriedade "Area de resultado (PELP)" (Selecao dinamica) no modelo de organizador das areas e grava o codigo
// da area em cada uma. Depois disso o vinculo e editado pela tela do OpenPMO; a API do painel le so esse dado.
// Carga unica: o organizador e reconhecido pelo nome igual ao rotulo da lista (apoc.text.clean, sem acento/caixa),
// so organizadores de primeiro nivel (sem organizador acima, como em cyphers/painel/areas.cypher), nao excluidos, no plano de origem. Idempotente.

MATCH (src:DynamicSelectionSource {listKey: 'pelp.area'})
MATCH (o:Organizer)-[bt:BELONGS_TO]->(:Plan)
WHERE coalesce(o.deleted, false) = false AND coalesce(bt.linked, false) = false
  AND NOT (o)-[:IS_IN*1..4]->(:Organizer)
  AND apoc.text.clean(o.name) = apoc.text.clean(src.label)
MATCH (o)-[:IS_INSTANCE_BY]->(wm:WorkpackModel)
WITH DISTINCT wm
WHERE NOT (wm)<-[:FEATURES]-(:DynamicSelectionModel {providerKey: 'pelp.area'})
OPTIONAL MATCH (wm)<-[:FEATURES]-(outra:PropertyModel)
WITH wm, coalesce(max(outra.sortIndex), 0) AS ultimo
CREATE (pm:PropertyModel:DynamicSelectionModel {
  name: '\u00C1rea de resultado (PELP)', label: '\u00C1rea de resultado (PELP)',
  helpText: '\u00C1rea de resultado do PELP 2047 que este organizador representa. Liga os objetivos estrat\u00E9gicos (lista PELP - Objetivos) \u00E0 \u00E1rea no painel.',
  providerKey: 'pelp.area', multipleSelection: false, required: false, active: true, fullLine: true,
  sortIndex: ultimo + 1
})-[:FEATURES]->(wm);

MATCH (src:DynamicSelectionSource {listKey: 'pelp.area'})
MATCH (o:Organizer)-[bt:BELONGS_TO]->(:Plan)
WHERE coalesce(o.deleted, false) = false AND coalesce(bt.linked, false) = false
  AND NOT (o)-[:IS_IN*1..4]->(:Organizer)
  AND apoc.text.clean(o.name) = apoc.text.clean(src.label)
MATCH (o)-[:IS_INSTANCE_BY]->(:WorkpackModel)<-[:FEATURES]-(pm:DynamicSelectionModel {providerKey: 'pelp.area'})
WITH DISTINCT o, src, pm
WHERE NOT (o)<-[:FEATURES]-(:Property)-[:IS_DRIVEN_BY]->(pm)
CREATE (p:Property:DynamicSelection {value: src.code, label: src.label})
CREATE (p)-[:FEATURES]->(o)
CREATE (p)-[:IS_DRIVEN_BY]->(pm);
