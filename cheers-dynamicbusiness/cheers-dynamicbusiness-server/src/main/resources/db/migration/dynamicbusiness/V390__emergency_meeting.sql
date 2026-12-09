-- 应急会议：会议号和参会人写在这起事件上。
-- 部门来自预案指挥机构。通知走站内信，是否发出记在参会人上。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_field (
    code, name, type, unit, description, source, status, max_relations, index_strategy, options,
    provider_code, semantic_type, creator, updater, tenant_id, governance_status)
SELECT 'emergency_meeting', '应急会议', 'JSON', NULL,
       '这起事件召开的应急会议。含会议号、名称、建会时间和参会人。参会人记下部门和是否已发通知。',
       f.source, f.status, f.max_relations, f.index_strategy, NULL,
       f.provider_code, f.semantic_type, 'V390', 'V390', f.tenant_id, f.governance_status
FROM dynamicbusiness.dynamic_field f
WHERE f.deleted = false AND f.code = 'command_org'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type et
      WHERE et.deleted = false AND et.tenant_id = f.tenant_id AND et.code = 'emergency')
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_field x
      WHERE x.deleted = false AND x.tenant_id = f.tenant_id AND x.code = 'emergency_meeting');

INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
    model_id, field_id, required, is_searchable, is_filterable, is_sortable, sort, field_source,
    creator, updater, tenant_id, model_code, field_code, create_visible, edit_visible, detail_visible,
    collection_point)
SELECT m.id, f.id, false, false, false, false, 42, NULL,
       'V390', 'V390', m.tenant_id, m.code, f.code, false, false, false, false
FROM dynamicbusiness.dynamic_model m
JOIN dynamicbusiness.dynamic_field f
  ON f.deleted = false AND f.tenant_id = m.tenant_id AND f.code = 'emergency_meeting'
WHERE m.deleted = false AND m.entity_type_code = 'emergency'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment a
      WHERE a.deleted = false AND a.model_id = m.id AND a.field_code = 'emergency_meeting');

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', 'hold_emergency_meeting', '召开应急会议', 'event_status', '预警,响应中', '',
       '[]'::jsonb,
       '[{"code":"meeting","name":"应急会议","required":true},{"code":"meetingNo","name":"会议号","required":true}]'::jsonb,
       '[]'::jsonb,
       '[
{"rule":"copy_input_value","field":"emergency_meeting","input":"meeting","required":true},
{"rule":"append_list_item","field":"event_timeline","kind":"emergency_meeting","fields":["meetingNo"]}
]'::jsonb,
       '召开应急会议', 'emergency-event', 'maintain', 15,
       'V390', 'V390', et.tenant_id
FROM (SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'emergency') et
WHERE NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_operation own
      WHERE own.deleted = false AND own.tenant_id = et.tenant_id
        AND own.entity_type_code = 'emergency' AND own.operation_code = 'hold_emergency_meeting');

INSERT INTO public.system_notify_template (
    id, name, code, nickname, content, type, params, status, remark, creator, updater, deleted
)
SELECT COALESCE((SELECT MAX(id) FROM public.system_notify_template), 0) + 1,
       '应急会议通知',
       'emergency_meeting_called',
       '应急指挥',
       '请参加{eventName}。会议号：{meetingNo}',
       2,
       '["meetingNo","eventName"]',
       0,
       '召开应急会议后发给已经选定的参会人',
       'V390',
       'V390',
       false
WHERE NOT EXISTS (
    SELECT 1 FROM public.system_notify_template own
    WHERE own.code = 'emergency_meeting_called' AND own.deleted = false
);
