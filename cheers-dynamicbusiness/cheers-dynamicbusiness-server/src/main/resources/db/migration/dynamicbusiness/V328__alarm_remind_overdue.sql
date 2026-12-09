-- 告警超时提醒。仍是未处理时追加脉络，不改处理状态。只给系统 executeInternal。
-- INSERT NOT EXISTS 幂等。不改已执行的迁移。
SET search_path TO dynamicbusiness;

WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('remind_overdue', '超时提醒', 'alarm_handling_status', '未处理', '',
     '[]'::jsonb,
     '[]'::jsonb,
     '[]'::jsonb,
     '[{"rule":"append_field_line","field":"alarm_handling_trace","line":"超时提醒。仍是未处理。"}]'::jsonb,
     '超时提醒', '', '', 9)
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'alarm'
    UNION SELECT 1
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'alarm', defs.operation_code, defs.operation_name, defs.state_field, defs.from_states, defs.to_state,
       defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects, defs.log_template,
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v328', 'flyway-v328', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'alarm' AND own.operation_code = defs.operation_code);
