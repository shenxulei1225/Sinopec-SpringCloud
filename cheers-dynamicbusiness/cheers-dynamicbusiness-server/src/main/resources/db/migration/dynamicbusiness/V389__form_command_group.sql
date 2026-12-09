-- 成立应急指挥小组：一次写下这一级指挥小组各职务的人，并在事件脉络留下名单。
-- 现场工作组不走这个操作。
-- 站内信模板给选定的小组成员发成立消息和名单。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', 'form_command_group', '成立应急指挥小组', 'event_status', '响应中,后期处置', '',
       '[]'::jsonb,
       '[{"code":"commandOrg","name":"指挥组名单","required":true},{"code":"roster","name":"应急指挥小组名单","required":true}]'::jsonb,
       '[]'::jsonb,
       '[
{"rule":"copy_input_value","field":"command_org","input":"commandOrg","required":true},
{"rule":"append_list_item","field":"event_timeline","kind":"command_group_formed","fields":["roster"]}
]'::jsonb,
       '成立应急指挥小组', 'emergency-event', 'maintain', 14,
       'V389', 'V389', et.tenant_id
FROM (SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'emergency') et
WHERE NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_operation own
      WHERE own.deleted = false AND own.tenant_id = et.tenant_id
        AND own.entity_type_code = 'emergency' AND own.operation_code = 'form_command_group');

INSERT INTO public.system_notify_template (
    id, name, code, nickname, content, type, params, status, remark, creator, updater, deleted
)
SELECT COALESCE((SELECT MAX(id) FROM public.system_notify_template), 0) + 1,
       '应急指挥小组成立',
       'command_group_formed',
       '应急指挥',
       '应急指挥小组已成立。名单：{roster}',
       2,
       '["roster"]',
       0,
       '成立应急指挥小组后发给小组成员',
       'V389',
       'V389',
       false
WHERE NOT EXISTS (
    SELECT 1 FROM public.system_notify_template own
    WHERE own.code = 'command_group_formed' AND own.deleted = false
);
