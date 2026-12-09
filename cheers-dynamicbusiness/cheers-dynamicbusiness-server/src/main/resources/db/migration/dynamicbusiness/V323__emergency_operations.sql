-- 应急事件目录业务操作。有 emergency 目录的租户写入；INSERT NOT EXISTS 幂等。
-- 状态权威：event_status（研判/启动/响应）与 case_status（结案）。字段只认平台编码。
-- 脉络追加走已登记效果 append_event_timeline，不把 JSON 当纯文本行追加。
SET search_path TO dynamicbusiness;

WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('intake', '人工接报', '', '', '',
     '[]'::jsonb,
     '[{"code":"source","name":"来源","required":true},{"code":"summary","name":"事件名称","required":true}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"set_value","field":"event_status","value":"待研判"},
{"rule":"set_value","field":"case_status","value":"处置中"},
{"rule":"append_event_timeline","kind":"intake","fields":["source","summary"]}
]'::jsonb,
     '人工接报', 'emergency-event', 'maintain', 0),
    ('from_alert', '告警转入', '', '', '',
     '[]'::jsonb,
     '[{"code":"source","name":"来源","required":true},{"code":"summary","name":"事件名称","required":true}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"set_value","field":"event_status","value":"待研判"},
{"rule":"set_value","field":"case_status","value":"处置中"},
{"rule":"append_event_timeline","kind":"intake","fields":["source","summary"]}
]'::jsonb,
     '告警转入', 'emergency-event', 'maintain', 1),
    ('assess_accept', '研判成立', 'event_status', '待研判', '待启动',
     '[]'::jsonb,
     '[{"code":"planId","name":"预案","required":true},{"code":"level","name":"响应等级","required":false},{"code":"comment","name":"研判意见","required":false},{"code":"eventType","name":"事件类型","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"set_value","field":"judged_real","value":"true"},
{"rule":"set_now","field":"assess_time"},
{"rule":"copy_input","input":"planId","field":"plan_id"},
{"rule":"copy_input","input":"level","field":"response_level"},
{"rule":"copy_input","input":"comment","field":"judge_comment"},
{"rule":"copy_input","input":"eventType","field":"event_type"},
{"rule":"append_event_timeline","kind":"assess","fields":["comment","planId","level"]}
]'::jsonb,
     '研判成立', 'emergency-event', 'maintain', 2),
    ('assess_reject', '研判不成立', 'event_status', '待研判', '不成立',
     '[]'::jsonb,
     '[{"code":"comment","name":"研判意见","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"set_value","field":"judged_real","value":"false"},
{"rule":"set_now","field":"assess_time"},
{"rule":"copy_input","input":"comment","field":"judge_comment"},
{"rule":"append_event_timeline","kind":"assess","fields":["comment"]}
]'::jsonb,
     '研判不成立', 'emergency-event', 'maintain', 3),
    ('start_response', '启动响应', 'event_status', '待启动', '响应中',
     '[]'::jsonb,
     '[{"code":"planId","name":"预案","required":true},{"code":"level","name":"响应等级","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"append_event_timeline","kind":"start_plan","fields":["planId","level"]}
]'::jsonb,
     '启动响应', 'emergency-event', 'maintain', 4),
    ('enter_aftermath', '进入后期处置', 'event_status', '响应中,待启动', '后期处置',
     '[]'::jsonb,
     '[{"code":"planId","name":"预案","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"append_event_timeline","kind":"enter_aftermath","fields":["planId"]}
]'::jsonb,
     '进入后期处置', 'emergency-event', 'maintain', 5),
    ('enter_warning', '进入预警', 'event_status', '响应中,后期处置', '待启动',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '进入预警', 'emergency-event', 'maintain', 6),
    ('resume_response', '回到响应', 'event_status', '后期处置', '响应中',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '回到响应', 'emergency-event', 'maintain', 7),
    ('change_level', '改变级别', 'event_status', '响应中', '响应中',
     '[{"field":"response_level","required":true}]'::jsonb,
     '[{"code":"planId","name":"预案","required":false},{"code":"fromLevel","name":"原级别","required":false},{"code":"toLevel","name":"新级别","required":true},{"code":"level","name":"级别","required":true}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"append_event_timeline","kind":"level_change","fields":["planId","fromLevel","toLevel","level"]}
]'::jsonb,
     '改变级别', 'emergency-event', 'maintain', 8),
    ('close_case', '结案', 'case_status', '处置中', '已结案',
     '[]'::jsonb, '[]'::jsonb,
     '[{"rule":"value_in","field":"event_status","values":["后期处置"],"message":"进入后期处置后才能结案"}]'::jsonb,
     '[
{"rule":"append_event_timeline","kind":"close_case","fields":[]}
]'::jsonb,
     '结案', 'emergency-event', 'maintain', 9),
    ('start_step', '开始步骤', 'event_status', '待启动,响应中', '',
     '[]'::jsonb,
     '[{"code":"planId","name":"预案","required":false},{"code":"level","name":"级别","required":true},{"code":"nodeKey","name":"步骤","required":true}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"append_event_timeline","kind":"step_started","fields":["planId","level","nodeKey"]}
]'::jsonb,
     '开始步骤', 'emergency-event', 'maintain', 10),
    ('complete_step', '完成步骤', 'event_status', '待启动,响应中', '',
     '[]'::jsonb,
     '[{"code":"planId","name":"预案","required":false},{"code":"level","name":"级别","required":true},{"code":"nodeKey","name":"步骤","required":true}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"append_event_timeline","kind":"step_completed","fields":["planId","level","nodeKey"]}
]'::jsonb,
     '完成步骤', 'emergency-event', 'maintain', 11),
    ('submit_report', '上报信息', 'event_status', '待启动,响应中', '',
     '[]'::jsonb,
     '[{"code":"planId","name":"预案","required":false},{"code":"level","name":"级别","required":true},{"code":"nodeKey","name":"步骤","required":true},{"code":"reportFormId","name":"信息表","required":false},{"code":"formData","name":"表单内容","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"append_event_timeline","kind":"submit_report","fields":["planId","level","nodeKey","reportFormId"]}
]'::jsonb,
     '上报信息', 'emergency-event', 'maintain', 12)
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'emergency'
    UNION SELECT 1
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', defs.operation_code, defs.operation_name, defs.state_field, defs.from_states, defs.to_state,
       defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects, defs.log_template,
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v323', 'flyway-v323', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'emergency' AND own.operation_code = defs.operation_code);
