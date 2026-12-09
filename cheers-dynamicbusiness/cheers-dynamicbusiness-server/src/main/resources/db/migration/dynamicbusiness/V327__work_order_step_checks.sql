-- 工单目录：执行页的步骤勾选落在这条工单记录上。
-- 不改 V316。旧工单步骤表不再接收新勾选。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, source, status, options, provider_code, semantic_type,
    creator, create_time, updater, update_time, deleted, tenant_id, governance_status)
SELECT 'work_order_step_checks', '步骤勾选', 'TEXT', 'SYSTEM', 1, NULL, NULL, NULL,
       'flyway-v327', CURRENT_TIMESTAMP, 'flyway-v327', CURRENT_TIMESTAMP, false, t.tenant_id, 'COMPANY'
FROM (SELECT DISTINCT tenant_id FROM dynamic_entity_type WHERE code = 'work_order' AND deleted = false
      UNION SELECT 1) t
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field f
    WHERE f.tenant_id = t.tenant_id AND f.code = 'work_order_step_checks' AND f.deleted = false);

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code, field_source, target_entity_type, sort, required,
    creator, create_time, updater, update_time, deleted, tenant_id)
SELECT m.id, f.id, m.code, f.code, 'LIBRARY', NULL, 95, false,
       'flyway-v327', CURRENT_TIMESTAMP, 'flyway-v327', CURRENT_TIMESTAMP, false, m.tenant_id
FROM dynamic_model m
JOIN dynamic_field f ON f.tenant_id = m.tenant_id AND f.code = 'work_order_step_checks' AND f.deleted = false
WHERE m.entity_type_code = 'work_order' AND m.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.tenant_id = m.tenant_id AND a.model_id = m.id AND a.field_code = 'work_order_step_checks'
        AND a.deleted = false);
