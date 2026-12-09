-- 预案的指挥班子与事件上的指挥组名单。口径见 docs/动态业务/应急指挥/应急指挥（权威）.md「应急预案」「启动响应」「确定指挥组人员」。
-- 1. 每个有应急预案目录的租户：字段库加「指挥班子」（command_org_template，JSON），配到应急预案的每个型号上。
--    之前预案页保存的指挥组和启动响应写的名单都没有对应字段，存不下来。
-- 2. 每个有应急事件目录的租户：字段库加「指挥组名单」（command_org，JSON），配到应急事件的每个型号上。
-- 3. 应急事件目录加业务操作「确定指挥组人员」：应急指挥服务换好一个席位的人后交来整份名单，原样写回，并记一条脉络。
-- 写法照 V333「资源要求」。已有同编码字段、已配上或已有这个操作时不重复写。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_field (
    code, name, type, unit, description, source, status, max_relations, index_strategy, options,
    provider_code, semantic_type, creator, updater, tenant_id, governance_status)
SELECT d.code, d.name, 'JSON', NULL, d.description,
       f.source, f.status, f.max_relations, f.index_strategy, NULL,
       f.provider_code, f.semantic_type, 'V336', 'V336', f.tenant_id, f.governance_status
FROM dynamicbusiness.dynamic_field f
CROSS JOIN (VALUES
    ('command_org_template', '指挥班子', 'emergentcy_plan',
     '按响应等级写要成立的指挥组。每组写组名、职责和席位；席位写席位名和需要的职务说明，不写人。'),
    ('command_org', '指挥组名单', 'emergency',
     '启动响应时从预案抄下的各级指挥组和席位。席位上的人由指挥人员选定，只存用户目录的人员编号。')
) AS d(code, name, catalog, description)
WHERE f.deleted = false AND f.code = 'start_rules'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type et
      WHERE et.deleted = false AND et.tenant_id = f.tenant_id AND et.code = d.catalog)
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_field x
      WHERE x.deleted = false AND x.tenant_id = f.tenant_id AND x.code = d.code);

INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
    model_id, field_id, required, is_searchable, is_filterable, is_sortable, sort, field_source,
    creator, updater, tenant_id, model_code, field_code, create_visible, edit_visible, detail_visible,
    collection_point)
SELECT m.id, f.id, false, false, false, false, 41, NULL,
       'V336', 'V336', m.tenant_id, m.code, f.code, d.visible, d.visible, d.visible, false
FROM (VALUES
    ('command_org_template', 'emergentcy_plan', true),
    ('command_org', 'emergency', false)
) AS d(code, catalog, visible)
JOIN dynamicbusiness.dynamic_model m
  ON m.deleted = false AND m.entity_type_code = d.catalog
JOIN dynamicbusiness.dynamic_field f
  ON f.deleted = false AND f.tenant_id = m.tenant_id AND f.code = d.code
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment a
    WHERE a.deleted = false AND a.model_id = m.id AND a.field_code = d.code);

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', 'assign_command_seat', '确定指挥组人员', 'event_status', '响应中,后期处置', '',
       '[]'::jsonb,
       '[{"code":"commandOrg","name":"指挥组名单","required":true},{"code":"groupName","name":"指挥组","required":true},{"code":"role","name":"席位","required":true}]'::jsonb,
       '[]'::jsonb,
       '[
{"rule":"copy_input_value","field":"command_org","input":"commandOrg","required":true},
{"rule":"append_list_item","field":"event_timeline","kind":"command_seat","fields":["groupName","role"],"rawFields":["formData"]}
]'::jsonb,
       '确定指挥组人员', 'emergency-event', 'maintain', 13,
       'V336', 'V336', et.tenant_id
FROM (SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'emergency') et
WHERE NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_operation own
      WHERE own.deleted = false AND own.tenant_id = et.tenant_id
        AND own.entity_type_code = 'emergency' AND own.operation_code = 'assign_command_seat');
