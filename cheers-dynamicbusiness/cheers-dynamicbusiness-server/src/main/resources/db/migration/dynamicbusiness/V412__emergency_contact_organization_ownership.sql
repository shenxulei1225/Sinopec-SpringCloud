-- 紧急通讯录按组织管理，和应急专家库同一条组织栏。
-- 原先左边那棵分类是把组织和部门再抄了一遍，不再作为浏览栏。
-- 站内应急资源不改。

INSERT INTO dynamicbusiness.dynamic_catalog_ownership (
    registry_code, field_code, target_registry_code, required, multi_valued,
    creator, updater, tenant_id
)
SELECT 'emergency_contact', 'organization_id', 'organization', true, false,
       'V412', 'V412', t.tenant_id
FROM dynamicbusiness.dynamic_entity_type t
WHERE t.deleted = false
  AND t.code = 'emergency_contact'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_catalog_ownership own
      WHERE own.tenant_id = t.tenant_id
        AND own.deleted = false
        AND own.registry_code = 'emergency_contact'
        AND own.field_code = 'organization_id'
  );

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET required = true,
    updater = 'V412',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'emergency_contact'
  AND field_code = 'organization_id'
  AND required IS DISTINCT FROM true;

UPDATE dynamicbusiness.dynamic_model_field_assignment
SET target_entity_type = 'organization',
    required = true,
    updater = 'V412',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND model_code = 'MODEL-emergency-contact'
  AND field_code = 'organization_id'
  AND (
      target_entity_type IS DISTINCT FROM 'organization'
      OR required IS DISTINCT FROM true
  );

UPDATE dynamicbusiness.dm_data_tab_layout
SET enabled = false,
    updater = 'V412',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'emergency_contact'
  AND column_kind = 'CATEGORY'
  AND enabled IS DISTINCT FROM false;
