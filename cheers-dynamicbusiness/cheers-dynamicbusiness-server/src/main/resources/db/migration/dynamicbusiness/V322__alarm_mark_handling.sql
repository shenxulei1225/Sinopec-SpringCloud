-- 告警「标记处理中」：照片告警核查等场景，未处理/处理中 → 处理中，并追加脉络行。
-- INSERT NOT EXISTS 幂等；不改 V317。
SET search_path TO dynamicbusiness;

WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('mark_handling', '标记处理中', 'alarm_handling_status', '未处理,处理中', '处理中',
     '[]'::jsonb,
     '[{"code":"note","name":"说明","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"append_field_line","field":"alarm_handling_trace","line":"安排核查。{note}状态改为处理中。"}
]'::jsonb,
     '标记处理中', 'alarm-records,security-alarm,security-intrusion', 'maintain', 8)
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
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v322', 'flyway-v322', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'alarm' AND own.operation_code = defs.operation_code);

-- 照片告警可直接转入应急：未处理/处理中也可点 to_emergency（原仅复核中）。
UPDATE dynamic_operation
SET from_states = '未处理,处理中,复核中',
    updater = 'flyway-v322',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'alarm'
  AND operation_code = 'to_emergency'
  AND from_states = '复核中';
