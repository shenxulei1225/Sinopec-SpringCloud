-- 专家库补到分公司。名单与集团这一份相同，指向同一份已经发布的预案。
-- 作业区和场站不建。谁能看见仍由数据范围决定，这里不改任何人的范围。

SET search_path TO dynamicbusiness;

INSERT INTO ent_emergency_expert_t1 (
    tenant_id, entity_type_code, model_id, name, code, parent_id, sort, status,
    custom_fields, creator, updater, deleted,
    organization_id, expert_plan_id, expert_post, expert_title, employer_name, mobile
)
SELECT src.tenant_id, src.entity_type_code, src.model_id, src.name,
       'EX-' || branch.id::text || '-' || src.expert_plan_id::text || '-S' || src.sort::text,
       0, src.sort, src.status,
       COALESCE(src.custom_fields, '{}'::jsonb), 'V407', 'V407', false,
       branch.id, src.expert_plan_id, src.expert_post, src.expert_title, src.employer_name, src.mobile
FROM ent_emergency_expert_t1 src
JOIN ent_organization_t1 src_org ON src_org.id = src.organization_id AND src_org.deleted = false
JOIN dynamic_model src_model ON src_model.id = src_org.model_id AND src_model.deleted = false
    AND src_model.name = '集团'
JOIN ent_organization_t1 branch ON branch.deleted = false AND branch.tenant_id = src.tenant_id
JOIN dynamic_model branch_model ON branch_model.id = branch.model_id AND branch_model.deleted = false
    AND branch_model.name = '分公司'
WHERE src.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM ent_emergency_expert_t1 own
      WHERE own.deleted = false
        AND own.organization_id = branch.id
        AND own.expert_plan_id = src.expert_plan_id
        AND own.name = src.name
        AND own.sort = src.sort
  );

INSERT INTO dynamic_entity_category_relation_t1 (
    entity_id, category_id, entity_type_code, sort, creator, updater, tenant_id
)
SELECT ent.id, rel.category_id, 'emergency_expert', ent.sort, 'V407', 'V407', ent.tenant_id
FROM ent_emergency_expert_t1 ent
JOIN ent_emergency_expert_t1 src
    ON src.deleted = false
   AND src.expert_plan_id = ent.expert_plan_id
   AND src.name = ent.name
   AND src.sort = ent.sort
JOIN ent_organization_t1 src_org ON src_org.id = src.organization_id AND src_org.deleted = false
JOIN dynamic_model src_model ON src_model.id = src_org.model_id AND src_model.deleted = false
    AND src_model.name = '集团'
JOIN dynamic_entity_category_relation_t1 rel
    ON rel.deleted = false
   AND rel.entity_type_code = 'emergency_expert'
   AND rel.entity_id = src.id
WHERE ent.deleted = false
  AND ent.creator = 'V407'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_category_relation_t1 own
      WHERE own.deleted = false
        AND own.entity_type_code = 'emergency_expert'
        AND own.entity_id = ent.id
        AND own.category_id = rel.category_id
  );

INSERT INTO dynamic_model_entity_relation_t1 (
    model_id, model_entity_type_code, entity_id, entity_type_code, sort, creator, updater, tenant_id
)
SELECT ent.model_id, 'emergency_expert', ent.id, 'emergency_expert', ent.sort, 'V407', 'V407', ent.tenant_id
FROM ent_emergency_expert_t1 ent
WHERE ent.deleted = false
  AND ent.creator = 'V407'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_entity_relation_t1 own
      WHERE own.deleted = false
        AND own.model_entity_type_code = 'emergency_expert'
        AND own.model_id = ent.model_id
        AND own.entity_id = ent.id
  );
