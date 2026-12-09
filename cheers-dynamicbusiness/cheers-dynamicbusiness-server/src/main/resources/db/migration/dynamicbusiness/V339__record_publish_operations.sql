-- 发布状态改由共用形状上的业务操作写入。
-- 成员是已经打开版本管理的目录。不改 V338。
SET search_path TO dynamicbusiness;

WITH tenants AS (
    SELECT DISTINCT tenant_id
    FROM dynamic_entity_type_capability
    WHERE deleted = FALSE AND enabled = TRUE AND capability_code = 'version-management'
)
INSERT INTO dynamic_shared_shape (code, name, field_codes, creator, updater, tenant_id)
SELECT 'record_publish', '版本发布', 'publish_status', 'flyway-v339', 'flyway-v339', tenants.tenant_id
FROM tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_shared_shape s
    WHERE s.deleted = FALSE AND s.tenant_id = tenants.tenant_id AND s.code = 'record_publish');

WITH members AS (
    SELECT DISTINCT tenant_id, entity_type_code
    FROM dynamic_entity_type_capability
    WHERE deleted = FALSE AND enabled = TRUE AND capability_code = 'version-management'
)
INSERT INTO dynamic_shared_shape_member (shape_code, entity_type_code, creator, updater, tenant_id)
SELECT 'record_publish', members.entity_type_code, 'flyway-v339', 'flyway-v339', members.tenant_id
FROM members
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_shared_shape_member m
    WHERE m.deleted = FALSE AND m.tenant_id = members.tenant_id
      AND m.shape_code = 'record_publish' AND m.entity_type_code = members.entity_type_code);

WITH defs(operation_code, operation_name, from_states, to_state, log_template, sort_no) AS (
    VALUES
    ('publish', '发布', 'UNPUBLISHED', 'PUBLISHED', '已发布', 1),
    ('unpublish', '撤回发布', 'PUBLISHED', 'UNPUBLISHED', '已撤回发布', 2)
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_shared_shape
    WHERE deleted = FALSE AND code = 'record_publish'
)
INSERT INTO dynamic_operation (
    entity_type_code, shared_shape_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'record_publish', 'record_publish', defs.operation_code, defs.operation_name, 'publish_status',
       defs.from_states, defs.to_state, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
       defs.log_template, '', '', defs.sort_no,
       'flyway-v339', 'flyway-v339', tenants.tenant_id
FROM defs CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'record_publish' AND own.operation_code = defs.operation_code);
