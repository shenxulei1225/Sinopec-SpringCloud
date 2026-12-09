-- 应急预案接上目录版本管理。
-- 同一业务编码可以有多版。发布状态只有已发布和未发布。
-- 已经写成「生效」的现有预案记为第 1 版并标成已发布。其余记为第 1 版、未发布。
-- 只填还没写过发布状态的行。再次执行不把已经撤回的版本改回已发布。
-- 不改已经启动的事件上记下的预案编号。
SET search_path TO dynamicbusiness;

DO $$
DECLARE
    plan_table text;
BEGIN
    FOREACH plan_table IN ARRAY ARRAY[
        'ent_emergentcy_plan',
        'ent_emergentcy_plan_t1',
        'ent_emergentcy_plan_t123'
    ]
    LOOP
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS version_no integer',
            plan_table);
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS publish_status character varying(32)',
            plan_table);
        EXECUTE format(
            'UPDATE dynamicbusiness.%I SET version_no = 1 WHERE version_no IS NULL',
            plan_table);
        EXECUTE format(
            $sql$
            UPDATE dynamicbusiness.%I
            SET publish_status = CASE
                WHEN deleted = false AND custom_fields->>'plan_status' = '生效' THEN 'PUBLISHED'
                ELSE 'UNPUBLISHED'
            END
            WHERE publish_status IS NULL
            $sql$,
            plan_table);
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ALTER COLUMN version_no SET DEFAULT 1',
            plan_table);
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ALTER COLUMN version_no SET NOT NULL',
            plan_table);
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ALTER COLUMN publish_status SET DEFAULT ''UNPUBLISHED''',
            plan_table);
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ALTER COLUMN publish_status SET NOT NULL',
            plan_table);
    END LOOP;
END $$;

DROP INDEX IF EXISTS dynamicbusiness.uk_ent_emergentcy_plan_code_tenant;
DROP INDEX IF EXISTS dynamicbusiness.uk_ent_emergentcy_plan_t1_code_tenant;

CREATE UNIQUE INDEX IF NOT EXISTS uk_ent_emergentcy_plan_code_version
    ON dynamicbusiness.ent_emergentcy_plan (code, tenant_id, version_no)
    WHERE deleted = false AND code IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uk_ent_emergentcy_plan_t1_code_version
    ON dynamicbusiness.ent_emergentcy_plan_t1 (code, tenant_id, version_no)
    WHERE deleted = false AND code IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uk_ent_emergentcy_plan_t123_code_version
    ON dynamicbusiness.ent_emergentcy_plan_t123 (code, tenant_id, version_no)
    WHERE deleted = false AND code IS NOT NULL;

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, default_value, description,
    sort_order, status, creator, updater, deleted, tenant_id, library_field_id,
    is_searchable, is_filterable, is_sortable)
SELECT
    'emergentcy_plan', 'version_no', '版本号', 'INTEGER', true, '1',
    '同一业务编码下的预案版本号',
    10, 1, 'flyway-v363', 'flyway-v363', false, catalog.tenant_id, lib.id,
    true, true, true
FROM dynamic_entity_type catalog
JOIN dynamic_field lib
  ON lib.deleted = false AND lib.tenant_id = catalog.tenant_id AND lib.code = 'version_no'
WHERE catalog.deleted = false AND catalog.code = 'emergentcy_plan'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_type_base_field own
      WHERE own.deleted = false AND own.tenant_id = catalog.tenant_id
        AND own.entity_type_code = 'emergentcy_plan' AND own.field_code = 'version_no');

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, default_value, description,
    sort_order, status, creator, updater, deleted, tenant_id, library_field_id,
    is_searchable, is_filterable, is_sortable)
SELECT
    'emergentcy_plan', 'publish_status', '发布状态', 'TEXT', false, 'UNPUBLISHED',
    'PUBLISHED=已发布；UNPUBLISHED=未发布',
    20, 1, 'flyway-v363', 'flyway-v363', false, catalog.tenant_id, lib.id,
    true, true, true
FROM dynamic_entity_type catalog
JOIN dynamic_field lib
  ON lib.deleted = false AND lib.tenant_id = catalog.tenant_id AND lib.code = 'publish_status'
WHERE catalog.deleted = false AND catalog.code = 'emergentcy_plan'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_type_base_field own
      WHERE own.deleted = false AND own.tenant_id = catalog.tenant_id
        AND own.entity_type_code = 'emergentcy_plan' AND own.field_code = 'publish_status');

INSERT INTO dynamic_entity_type_capability (
    tenant_id, entity_type_code, capability_code, enabled, creator, updater, deleted)
SELECT catalog.tenant_id, 'emergentcy_plan', 'version-management', true,
       'flyway-v363', 'flyway-v363', false
FROM dynamic_entity_type catalog
WHERE catalog.deleted = false AND catalog.code = 'emergentcy_plan'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_type_capability own
      WHERE own.deleted = false AND own.tenant_id = catalog.tenant_id
        AND own.entity_type_code = 'emergentcy_plan'
        AND own.capability_code = 'version-management');

WITH tenants AS (
    SELECT DISTINCT tenant_id
    FROM dynamic_entity_type_capability
    WHERE deleted = FALSE AND enabled = TRUE AND capability_code = 'version-management'
)
INSERT INTO dynamic_shared_shape (code, name, field_codes, creator, updater, tenant_id)
SELECT 'record_publish', '版本发布', 'publish_status', 'flyway-v363', 'flyway-v363', tenants.tenant_id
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
SELECT 'record_publish', members.entity_type_code, 'flyway-v363', 'flyway-v363', members.tenant_id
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
       'flyway-v363', 'flyway-v363', tenants.tenant_id
FROM defs CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'record_publish' AND own.operation_code = defs.operation_code);
