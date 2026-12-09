-- 指派现场工作组：只写这一起事件的现场工作组名单。
-- I 级和 II 级才能指派。不改预案，也不改应急指挥人员配置。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', 'assign_field_group', '指派现场工作组', 'event_status', '响应中,后期处置', '',
       '[]'::jsonb,
       '[{"code":"commandOrg","name":"指挥组名单","required":true},{"code":"roster","name":"现场工作组名单","required":true}]'::jsonb,
       '[]'::jsonb,
       '[
{"rule":"copy_input_value","field":"command_org","input":"commandOrg","required":true},
{"rule":"append_list_item","field":"event_timeline","kind":"field_group_assigned","fields":["roster"]}
]'::jsonb,
       '指派现场工作组', 'emergency-event', 'maintain', 15,
       'V427', 'V427', et.tenant_id
FROM (SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'emergency') et
WHERE NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_operation own
      WHERE own.deleted = false AND own.tenant_id = et.tenant_id
        AND own.entity_type_code = 'emergency' AND own.operation_code = 'assign_field_group');
