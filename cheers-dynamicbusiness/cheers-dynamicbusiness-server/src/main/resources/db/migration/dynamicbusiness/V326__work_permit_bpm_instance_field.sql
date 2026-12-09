-- 作业许可：流程实例编号字段。提交审批效果写入 permit_bpm_instance_id。
-- 不改 V325。
SET search_path TO dynamicbusiness;

-- 字段库
INSERT INTO dynamic_field (
    code, name, type, source, status, options, provider_code, semantic_type,
    creator, create_time, updater, update_time, deleted, tenant_id, governance_status)
SELECT
    'permit_bpm_instance_id', '审批流程实例', 'TEXT', 'SYSTEM', 1, NULL, NULL, NULL,
    'flyway-v326', CURRENT_TIMESTAMP, 'flyway-v326', CURRENT_TIMESTAMP, false, tenants.tenant_id, 'COMPANY'
FROM (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'work_permit'
    UNION SELECT 1
) tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field f
    WHERE f.deleted = false AND f.tenant_id = tenants.tenant_id
      AND f.code = 'permit_bpm_instance_id');

-- 目录基础字段
INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, sort_order,
    status, library_field_id, creator, create_time, updater, update_time, deleted, tenant_id,
    is_searchable, is_filterable, is_sortable)
SELECT
    'work_permit', 'permit_bpm_instance_id', '审批流程实例', 'TEXT', false, 20,
    1, f.id, 'flyway-v326', CURRENT_TIMESTAMP, 'flyway-v326', CURRENT_TIMESTAMP, false, tenants.tenant_id,
    false, false, false
FROM (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'work_permit'
    UNION SELECT 1
) tenants
JOIN dynamic_field f
  ON f.deleted = false AND f.tenant_id = tenants.tenant_id AND f.code = 'permit_bpm_instance_id'
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_entity_type_base_field bf
    WHERE bf.deleted = false AND bf.tenant_id = tenants.tenant_id
      AND bf.entity_type_code = 'work_permit' AND bf.field_code = 'permit_bpm_instance_id');

-- 型号分配（有 work_permit 型号的租户）
INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code,
    required, is_searchable, is_filterable, is_sortable, sort,
    default_value, target_entity_type, field_source,
    creator, create_time, updater, update_time, deleted, tenant_id)
SELECT
    m.id, f.id, m.code, 'permit_bpm_instance_id',
    false, false, false, false, 20,
    NULL, NULL, 'BASE',
    'flyway-v326', CURRENT_TIMESTAMP, 'flyway-v326', CURRENT_TIMESTAMP, false, m.tenant_id
FROM dynamic_model m
JOIN dynamic_field f
  ON f.deleted = false AND f.tenant_id = m.tenant_id AND f.code = 'permit_bpm_instance_id'
WHERE m.deleted = false AND m.entity_type_code = 'work_permit'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.deleted = false AND a.tenant_id = m.tenant_id
        AND a.model_id = m.id AND a.field_code = 'permit_bpm_instance_id');

-- 物理列（租户专用表）
DO $$
DECLARE
    t bigint;
    tbl text;
BEGIN
    FOR t IN
        SELECT DISTINCT tenant_id FROM dynamic_entity_type
        WHERE deleted = false AND code = 'work_permit'
        UNION SELECT 1
    LOOP
        tbl := format('ent_work_permit_t%s', t);
        IF to_regclass('dynamicbusiness.' || tbl) IS NULL THEN
            CONTINUE;
        END IF;
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS permit_bpm_instance_id varchar(64)',
            tbl);
    END LOOP;
END $$;
