-- 应急事件阶段只留一份 event_status：待研判、预警、响应中、后期处置、结案。
-- 进入哪个阶段，就执行哪一条业务操作，由操作改状态。
-- 预案和等级是操作输入，不是状态。结案不再写 case_status。
-- 旧的待启动并入预警，不成立并入结案。case_status 已结案的事件，阶段改为结案。

UPDATE dynamicbusiness.dynamic_operation
SET from_states = '待研判,预警,响应中,后期处置,结案',
    to_state = '预警',
    state_field = 'event_status',
    extra_inputs = '[{"code":"planId","name":"预案","required":true}]'::jsonb,
    effects = '[
      {"rule":"set_value","field":"judged_real","value":"true"},
      {"rule":"copy_input","field":"plan_id","input":"planId"},
      {"kind":"enter_warning","rule":"append_list_item","field":"event_timeline","fields":["planId"],"rawFields":["formData"]}
    ]'::jsonb,
    criteria = '[]'::jsonb,
    updater = 'flyway-v338',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code = 'enter_warning';

UPDATE dynamicbusiness.dynamic_operation
SET from_states = '待研判,预警,后期处置,结案',
    to_state = '响应中',
    state_field = 'event_status',
    effects = '[
      {"rule":"set_value","field":"judged_real","value":"true"},
      {"rule":"copy_input","field":"plan_id","input":"planId"},
      {"rule":"copy_input_value","field":"command_org","input":"commandOrg","required":true},
      {"rule":"copy_input_value","field":"current_plan_state","input":"currentPlanState","required":true},
      {"rule":"copy_input_value","field":"response_level","input":"level"},
      {"kind":"start_plan","rule":"append_list_item","field":"event_timeline","fields":["planId","level"],"rawFields":["formData"]}
    ]'::jsonb,
    updater = 'flyway-v338',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code = 'start_response';

UPDATE dynamicbusiness.dynamic_operation
SET from_states = '待研判,预警,响应中,结案',
    to_state = '后期处置',
    state_field = 'event_status',
    effects = '[
      {"rule":"set_value","field":"judged_real","value":"true"},
      {"rule":"copy_input","field":"plan_id","input":"planId"},
      {"kind":"enter_aftermath","rule":"append_list_item","field":"event_timeline","fields":["planId"],"rawFields":["formData"]}
    ]'::jsonb,
    updater = 'flyway-v338',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code = 'enter_aftermath';

UPDATE dynamicbusiness.dynamic_operation
SET from_states = '待研判,预警,响应中,后期处置',
    to_state = '结案',
    state_field = 'event_status',
    criteria = '[]'::jsonb,
    effects = '[
      {"rule":"set_value","field":"judged_real","value":"false"},
      {"rule":"set_now","field":"assess_time"},
      {"kind":"close_case","rule":"append_list_item","field":"event_timeline","fields":[],"rawFields":["formData"]}
    ]'::jsonb,
    updater = 'flyway-v338',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code = 'close_case';

UPDATE dynamicbusiness.dynamic_operation
SET to_state = '',
    from_states = '',
    updater = 'flyway-v338',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code IN ('assess_accept', 'assess_reject', 'resume_response');

UPDATE dynamicbusiness.dynamic_operation
SET effects = effects || '[{"rule":"copy_input","field":"plan_id","input":"planId"}]'::jsonb,
    updater = 'flyway-v338',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code = 'change_level'
  AND effects::text NOT LIKE '%"field": "plan_id"%'
  AND effects::text NOT LIKE '%"field":"plan_id"%';

UPDATE dynamicbusiness.dynamic_operation
SET from_states = '预警,响应中',
    updater = 'flyway-v338',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code IN ('start_step', 'complete_step', 'submit_report');

UPDATE dynamicbusiness.ent_emergency_t1
SET custom_fields = jsonb_set(custom_fields, '{event_status}', '"预警"', true)
WHERE deleted = FALSE
  AND custom_fields->>'event_status' = '待启动'
  AND coalesce(custom_fields->>'case_status', '') <> '已结案';

UPDATE dynamicbusiness.ent_emergency_t123
SET custom_fields = jsonb_set(custom_fields, '{event_status}', '"预警"', true)
WHERE deleted = FALSE
  AND custom_fields->>'event_status' = '待启动'
  AND coalesce(custom_fields->>'case_status', '') <> '已结案';

UPDATE dynamicbusiness.ent_emergency_t1
SET custom_fields = jsonb_set(custom_fields, '{event_status}', '"结案"', true)
WHERE deleted = FALSE
  AND (custom_fields->>'event_status' = '不成立' OR custom_fields->>'case_status' = '已结案');

UPDATE dynamicbusiness.ent_emergency_t123
SET custom_fields = jsonb_set(custom_fields, '{event_status}', '"结案"', true)
WHERE deleted = FALSE
  AND (custom_fields->>'event_status' = '不成立' OR custom_fields->>'case_status' = '已结案');
