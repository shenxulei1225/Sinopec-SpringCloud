-- 专家只留在集团。省公司和分公司上的是同一批人的副本。
-- 数据页点集团时会把下级单位的人一起列出来，副本会重复出现。

SET search_path TO dynamicbusiness;

UPDATE dynamic_entity_category_relation_t1 rel
SET deleted = true, updater = 'V408', update_time = CURRENT_TIMESTAMP
FROM ent_emergency_expert_t1 ent
JOIN ent_organization_t1 org ON org.id = ent.organization_id
JOIN dynamic_model model ON model.id = org.model_id AND model.deleted = false
WHERE rel.deleted = false
  AND rel.entity_type_code = 'emergency_expert'
  AND rel.entity_id = ent.id
  AND ent.deleted = false
  AND model.name <> '集团';

UPDATE dynamic_model_entity_relation_t1 rel
SET deleted = true, updater = 'V408', update_time = CURRENT_TIMESTAMP
FROM ent_emergency_expert_t1 ent
JOIN ent_organization_t1 org ON org.id = ent.organization_id
JOIN dynamic_model model ON model.id = org.model_id AND model.deleted = false
WHERE rel.deleted = false
  AND rel.entity_type_code = 'emergency_expert'
  AND rel.entity_id = ent.id
  AND ent.deleted = false
  AND model.name <> '集团';

UPDATE ent_emergency_expert_t1 ent
SET deleted = true, updater = 'V408', update_time = CURRENT_TIMESTAMP
FROM ent_organization_t1 org
JOIN dynamic_model model ON model.id = org.model_id AND model.deleted = false
WHERE ent.organization_id = org.id
  AND ent.deleted = false
  AND model.name <> '集团';
