-- 下达启动指令和宣布解除发出的指令单，追加到这起事件的脉络。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', 'issue_response_order', '发出指令单', 'event_status', '响应中', '',
       '[]'::jsonb,
       '[{"code":"planId","name":"预案","required":false},{"code":"level","name":"级别","required":true},{"code":"nodeKey","name":"步骤","required":true},{"code":"issuer","name":"签发人","required":false},{"code":"issuedAt","name":"签发时间","required":true},{"code":"transmitter","name":"传令人","required":true},{"code":"transmittedAt","name":"传令时间","required":true},{"code":"orderContent","name":"命令内容","required":true}]'::jsonb,
       '[]'::jsonb,
       '[
{"rule":"append_list_item","field":"event_timeline","kind":"response_order","fields":["planId","level","nodeKey","issuer","issuedAt","transmitter","transmittedAt","orderContent"]}
]'::jsonb,
       '发出指令单', 'emergency-event', 'maintain', 17,
       'V431', 'V431', et.tenant_id
FROM (SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'emergency') et
WHERE NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_operation own
      WHERE own.deleted = false AND own.tenant_id = et.tenant_id
        AND own.entity_type_code = 'emergency' AND own.operation_code = 'issue_response_order');
