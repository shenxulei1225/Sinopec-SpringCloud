-- 预案上的应急流程图，以及事件上当前停住的框。
-- 图存在应急预案的 response_flow_graph。事件只记 flow_node_id，阶段仍由原有业务操作改。
-- 写法照 V336。已有同编码字段或已有这个操作时不重复写。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_field (
    code, name, type, unit, description, source, status, max_relations, index_strategy, options,
    provider_code, semantic_type, creator, updater, tenant_id, governance_status)
SELECT d.code, d.name, d.type, NULL, d.description,
       f.source, f.status, f.max_relations, f.index_strategy, NULL,
       f.provider_code, f.semantic_type, 'V343', 'V343', f.tenant_id, f.governance_status
FROM dynamicbusiness.dynamic_field f
CROSS JOIN (VALUES
    ('response_flow_graph', '应急流程图', 'JSON', 'emergentcy_plan',
     '这一份预案的应急流程图。框、箭头、判断和事项都写在这张图上。不写人，不写电话。'),
    ('flow_node_id', '当前流程框', 'TEXT', 'emergency',
     '这起事件在预案流程图上停住的框。阶段不写在这里。')
) AS d(code, name, type, catalog, description)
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
SELECT m.id, f.id, false, false, false, false, 42, NULL,
       'V343', 'V343', m.tenant_id, m.code, f.code, d.visible, d.visible, d.visible, false
FROM (VALUES
    ('response_flow_graph', 'emergentcy_plan', true),
    ('flow_node_id', 'emergency', false)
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
SELECT 'emergency', 'set_flow_node', '记下流程位置', 'event_status', '待研判,预警,响应中,后期处置,结案', '',
       '[]'::jsonb,
       '[{"code":"flowNodeId","name":"当前流程框","required":true},{"code":"nodeLabel","name":"框上的字","required":true}]'::jsonb,
       '[]'::jsonb,
       '[
{"rule":"copy_input_value","field":"flow_node_id","input":"flowNodeId","required":true},
{"rule":"append_list_item","field":"event_timeline","kind":"flow_step","fields":["nodeLabel"],"rawFields":["formData"]}
]'::jsonb,
       '记下流程位置', 'emergency-event', 'maintain', 14,
       'V343', 'V343', et.tenant_id
FROM (SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'emergency') et
WHERE NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_operation own
      WHERE own.deleted = false AND own.tenant_id = et.tenant_id
        AND own.entity_type_code = 'emergency' AND own.operation_code = 'set_flow_node');
