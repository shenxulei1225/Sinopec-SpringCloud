-- 指挥页可以改选一步的状态。后一次选择追加到事件脉络，覆盖前面的开始或完成。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', 'set_step_status', '改选步骤状态', 'event_status', '预警,响应中,后期处置', '',
       '[]'::jsonb,
       '[{"code":"planId","name":"预案","required":false},{"code":"level","name":"级别","required":true},{"code":"nodeKey","name":"步骤","required":true},{"code":"runStatus","name":"状态","required":true}]'::jsonb,
       '[]'::jsonb,
       '[
{"rule":"append_list_item","field":"event_timeline","kind":"step_status","fields":["planId","level","nodeKey","runStatus"]}
]'::jsonb,
       '改选步骤状态', 'emergency-event', 'maintain', 16,
       'V430', 'V430', et.tenant_id
FROM (SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'emergency') et
WHERE NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_operation own
      WHERE own.deleted = false AND own.tenant_id = et.tenant_id
        AND own.entity_type_code = 'emergency' AND own.operation_code = 'set_step_status');
