-- 告警人工关闭。与信号关闭 signal_close 分开：signal_close 只给系统 executeInternal。
-- 有 alarm 目录的租户写入；INSERT NOT EXISTS 幂等。字段只认平台编码。
SET search_path TO dynamicbusiness;

WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('close', '关闭', 'alarm_handling_status',
     '未处理,处理中,复核中,维修中,应急事件处理', '已处理',
     '[]'::jsonb,
     '[{"code":"note","name":"说明","required":false}]'::jsonb,
     '[]'::jsonb,
     '[{"rule":"append_field_line","field":"alarm_handling_trace","line":"关闭。{note}状态改为已处理。"}]'::jsonb,
     '人工关闭', 'alarm-records,security-alarm,security-intrusion', 'maintain', 8)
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
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v319', 'flyway-v319', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'alarm' AND own.operation_code = defs.operation_code);
