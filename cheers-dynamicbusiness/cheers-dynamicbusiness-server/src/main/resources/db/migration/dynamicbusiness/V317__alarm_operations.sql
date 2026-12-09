-- 告警目录业务操作。有 alarm 目录的租户写入；INSERT NOT EXISTS 幂等。
-- 字段只认平台编码。禁止按中文名找字段。不改 V312–V316。
SET search_path TO dynamicbusiness;

WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('create', '新建', '', '', '',
     '[]'::jsonb, '[]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"set_value","field":"alarm_handling_status","value":"未处理"},
{"rule":"set_value","field":"alarm_review_status","value":"未复核"}
]'::jsonb,
     '', '', '', 0),
    ('review_confirm', '复核属实', 'alarm_handling_status', '未处理,处理中', '复核中',
     '[]'::jsonb,
     '[{"code":"note","name":"说明","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"set_value","field":"alarm_review_status","value":"已复核"},
{"rule":"append_field_line","field":"alarm_handling_trace","line":"人工复核。结果属实。{note}状态改为复核中。"}
]'::jsonb,
     '复核属实', 'alarm-records,security-alarm,security-intrusion', 'maintain', 1),
    ('review_dismiss', '复核关闭', 'alarm_handling_status', '未处理,处理中', '已处理',
     '[]'::jsonb,
     '[{"code":"result","name":"复核结果","required":true},{"code":"note","name":"说明","required":false}]'::jsonb,
     '[{"rule":"value_in","field":"$input:result","values":["误报","重复"],"message":"复核关闭只能选误报或重复"}]'::jsonb,
     '[
{"rule":"set_value","field":"alarm_review_status","value":"已复核"},
{"rule":"append_field_line","field":"alarm_handling_trace","line":"人工复核。结果{result}。{note}状态改为已处理。"}
]'::jsonb,
     '复核关闭', 'alarm-records,security-alarm,security-intrusion', 'maintain', 2),
    ('dispatch_review', '派复核工单', 'alarm_handling_status', '未处理,处理中', '复核中',
     '[]'::jsonb,
     '[{"code":"teamId","name":"班组","required":true},{"code":"assigneeUserId","name":"执行人","required":false},{"code":"note","name":"说明","required":false},{"code":"title","name":"工单标题","required":false},{"code":"teamName","name":"班组名称","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"create_linked_record","catalog":"work_order","modelCode":"work_order_review",
 "carry":{"facility_id":"facility_id","work_order_source_alarm":"$entityId"},
 "fromInputs":{"work_order_team":"teamId","work_order_assignee":"assigneeUserId","work_order_content":"note"},
 "set":{"work_order_status":"DISPATCHED"},"nameFrom":"title"},
{"rule":"append_field_line","field":"alarm_handling_trace","line":"派复核工单。派给{teamName}。状态改为复核中。"}
]'::jsonb,
     '已派复核工单', 'alarm-records,security-alarm,security-intrusion', 'maintain', 3),
    ('transfer_repair', '转维修', 'alarm_handling_status', '复核中', '维修中',
     '[]'::jsonb,
     '[{"code":"teamId","name":"班组","required":true},{"code":"assigneeUserId","name":"执行人","required":false},{"code":"workContent","name":"工作内容","required":true},{"code":"title","name":"工单标题","required":false},{"code":"teamName","name":"班组名称","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"create_linked_record","catalog":"work_order","modelCode":"work_order_repair",
 "carry":{"facility_id":"facility_id","work_order_source_alarm":"$entityId"},
 "fromInputs":{"work_order_team":"teamId","work_order_assignee":"assigneeUserId","work_order_content":"workContent","work_order_fault_phenomenon":"workContent"},
 "set":{"work_order_status":"DISPATCHED"},"nameFrom":"title"},
{"rule":"append_field_line","field":"alarm_handling_trace","line":"转维修。派给{teamName}。状态改为维修中。"}
]'::jsonb,
     '已转维修', 'alarm-records,security-alarm,security-intrusion', 'maintain', 4),
    ('to_emergency', '转入应急', 'alarm_handling_status', '复核中', '应急事件处理',
     '[]'::jsonb, '[]'::jsonb,
     '[]'::jsonb,
     '[{"rule":"append_field_line","field":"alarm_handling_trace","line":"转入应急事件。状态改为应急事件处理。"}]'::jsonb,
     '已转入应急', 'alarm-records,security-alarm,security-intrusion', 'maintain', 5),
    ('shelve', '搁置', 'alarm_handling_status', '未处理,处理中,复核中', '',
     '[]'::jsonb,
     '[{"code":"until","name":"搁置到","required":true}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"copy_input","input":"until","field":"alarm_shelved_until"},
{"rule":"append_field_line","field":"alarm_handling_trace","line":"搁置到{until}。"}
]'::jsonb,
     '已搁置', 'alarm-records,security-alarm,security-intrusion', 'maintain', 6),
    ('signal_close', '信号关闭', 'alarm_handling_status',
     '未处理,处理中,复核中,维修中,应急事件处理', '已处理',
     '[]'::jsonb, '[]'::jsonb,
     '[]'::jsonb,
     '[{"rule":"append_field_line","field":"alarm_handling_trace","line":"关闭。状态改为已处理。"}]'::jsonb,
     '信号关闭', '', '', 7)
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
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v317', 'flyway-v317', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'alarm' AND own.operation_code = defs.operation_code);

-- 工单完工回写告警已用「已处理」（V316）。此处仅核对：若历史库误写成「已关闭」则收口为「已处理」。
UPDATE dynamic_operation
SET effects = replace(effects::text, '"alarm_handling_status":"已关闭"', '"alarm_handling_status":"已处理"')::jsonb,
    updater = 'flyway-v317',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'work_order'
  AND operation_code = 'complete'
  AND effects::text LIKE '%"alarm_handling_status":"已关闭"%';
