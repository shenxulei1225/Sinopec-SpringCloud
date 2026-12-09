-- 一次具体作业的作业方案。
-- 管什么：在作业许可上记下所选标准作业流程，以及流程里每一条标准作业规程这一次的实施细节。
-- 不管什么：不新建方案目录，不抄规程的步骤正文，不改标准作业库，不改标准作业流程。
-- 打开页面不补这份方案。没有方案时，作业方案这一格保持未写入。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, source, status, options, provider_code, semantic_type,
    creator, create_time, updater, update_time, deleted, tenant_id, governance_status)
SELECT
    'work_plan', '作业方案', 'JSON', 'SYSTEM', 1, NULL, NULL, NULL,
    'flyway-v499', CURRENT_TIMESTAMP, 'flyway-v499', CURRENT_TIMESTAMP, false, tenants.tenant_id, 'COMPANY'
FROM (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'work_permit'
) tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field f
    WHERE f.deleted = false AND f.tenant_id = tenants.tenant_id AND f.code = 'work_plan'
);

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, sort_order,
    status, library_field_id, creator, create_time, updater, update_time, deleted, tenant_id,
    is_searchable, is_filterable, is_sortable, description)
SELECT
    'work_permit', 'work_plan', '作业方案', 'JSON', false, 22,
    1, f.id, 'flyway-v499', CURRENT_TIMESTAMP, 'flyway-v499', CURRENT_TIMESTAMP, false, tenants.tenant_id,
    false, false, false,
    '所选标准作业流程，以及每一条标准作业规程这一次的地点、时间、设备、人员、与规程的差别'
FROM (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'work_permit'
) tenants
JOIN dynamic_field f
  ON f.deleted = false AND f.tenant_id = tenants.tenant_id AND f.code = 'work_plan'
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_entity_type_base_field bf
    WHERE bf.deleted = false AND bf.tenant_id = tenants.tenant_id
      AND bf.entity_type_code = 'work_permit' AND bf.field_code = 'work_plan'
);

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code,
    required, is_searchable, is_filterable, is_sortable, sort,
    default_value, target_entity_type, field_source,
    creator, create_time, updater, update_time, deleted, tenant_id)
SELECT
    m.id, f.id, m.code, 'work_plan',
    false, false, false, false, 22,
    NULL, NULL, 'BASE',
    'flyway-v499', CURRENT_TIMESTAMP, 'flyway-v499', CURRENT_TIMESTAMP, false, m.tenant_id
FROM dynamic_model m
JOIN dynamic_field f
  ON f.deleted = false AND f.tenant_id = m.tenant_id AND f.code = 'work_plan'
WHERE m.deleted = false AND m.entity_type_code = 'work_permit'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.deleted = false AND a.tenant_id = m.tenant_id
        AND a.model_id = m.id AND a.field_code = 'work_plan'
  );

DO $$
DECLARE
    rec record;
    v_table text;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamic_entity_type
        WHERE deleted = false AND code = 'work_permit'
    LOOP
        v_table := 'ent_work_permit_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS work_plan jsonb',
            v_table
        );
    END LOOP;
END;
$$;
