-- 工单接到业务操作：复核型号与字段；有工单目录的租户写入工单业务操作。
-- 字段与型号编码见 WorkOrderFieldCodes。禁止按中文名找字段。
SET search_path TO dynamicbusiness;

-- A. 平台字段：来源告警、复核结果
INSERT INTO dynamic_field (
    code, name, type, source, status, options, provider_code, semantic_type,
    creator, create_time, updater, update_time, deleted, tenant_id, governance_status)
SELECT 'work_order_source_alarm', '来源告警', 'ENTITY_REF', 'SYSTEM', 1, NULL,
       'dynamic-entity:alarm', NULL,
       'flyway-v316', CURRENT_TIMESTAMP, 'flyway-v316', CURRENT_TIMESTAMP, false, t.tenant_id, 'COMPANY'
FROM (SELECT DISTINCT tenant_id FROM dynamic_entity_type WHERE code = 'work_order' AND deleted = false
      UNION SELECT 1) t
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field f
    WHERE f.tenant_id = t.tenant_id AND f.code = 'work_order_source_alarm' AND f.deleted = false);

INSERT INTO dynamic_field (
    code, name, type, source, status, options, provider_code, semantic_type,
    creator, create_time, updater, update_time, deleted, tenant_id, governance_status)
SELECT 'work_order_review_result', '复核结果', 'ENUM', 'SYSTEM', 1,
       '[{"label":"属实","value":"属实"},{"label":"误报","value":"误报"},{"label":"重复","value":"重复"}]',
       NULL, NULL,
       'flyway-v316', CURRENT_TIMESTAMP, 'flyway-v316', CURRENT_TIMESTAMP, false, t.tenant_id, 'COMPANY'
FROM (SELECT DISTINCT tenant_id FROM dynamic_entity_type WHERE code = 'work_order' AND deleted = false
      UNION SELECT 1) t
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field f
    WHERE f.tenant_id = t.tenant_id AND f.code = 'work_order_review_result' AND f.deleted = false);

-- B. 维修型号补上来源告警
INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code, field_source, target_entity_type, sort, required,
    creator, create_time, updater, update_time, deleted, tenant_id)
SELECT m.id, f.id, m.code, f.code, 'LIBRARY', 'alarm', 90, false,
       'flyway-v316', CURRENT_TIMESTAMP, 'flyway-v316', CURRENT_TIMESTAMP, false, m.tenant_id
FROM dynamic_model m
JOIN dynamic_field f ON f.tenant_id = m.tenant_id AND f.code = 'work_order_source_alarm' AND f.deleted = false
WHERE m.code = 'work_order_repair' AND m.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.tenant_id = m.tenant_id AND a.model_id = m.id AND a.field_code = 'work_order_source_alarm'
        AND a.deleted = false);

-- C. 复核型号：从维修复制分配，去掉报修专有字段，加上来源告警与复核结果
INSERT INTO dynamic_model (
    code, name, entity_type_code, domain, description, status, sort, creator, create_time,
    updater, update_time, deleted, tenant_id, governance_status)
SELECT 'work_order_review', '复核', 'work_order',
       COALESCE(NULLIF(m.domain, ''), '复核'), '告警复核工单', 1, COALESCE(m.sort, 0) + 10,
       'flyway-v316', CURRENT_TIMESTAMP, 'flyway-v316', CURRENT_TIMESTAMP, false, m.tenant_id, 'COMPANY'
FROM dynamic_model m
WHERE m.code = 'work_order_repair' AND m.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model own
      WHERE own.tenant_id = m.tenant_id AND own.code = 'work_order_review' AND own.deleted = false);

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code, field_source, target_entity_type, sort, required,
    default_value, creator, create_time, updater, update_time, deleted, tenant_id)
SELECT review.id, src.field_id, review.code, src.field_code, src.field_source, src.target_entity_type,
       src.sort, src.required, src.default_value,
       'flyway-v316', CURRENT_TIMESTAMP, 'flyway-v316', CURRENT_TIMESTAMP, false, review.tenant_id
FROM dynamic_model review
JOIN dynamic_model repair ON repair.tenant_id = review.tenant_id AND repair.code = 'work_order_repair'
    AND repair.deleted = false
JOIN dynamic_model_field_assignment src ON src.model_id = repair.id AND src.deleted = false
WHERE review.code = 'work_order_review' AND review.deleted = false
  AND src.field_code NOT IN (
      'work_order_repair_request', 'work_order_fault_phenomenon', 'work_order_cause',
      'work_order_remedy', 'work_order_labor_hours', 'work_order_spare_parts')
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment own
      WHERE own.tenant_id = review.tenant_id AND own.model_id = review.id
        AND own.field_code = src.field_code AND own.deleted = false);

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code, field_source, sort, required,
    creator, create_time, updater, update_time, deleted, tenant_id)
SELECT m.id, f.id, m.code, f.code, 'LIBRARY', 95, true,
       'flyway-v316', CURRENT_TIMESTAMP, 'flyway-v316', CURRENT_TIMESTAMP, false, m.tenant_id
FROM dynamic_model m
JOIN dynamic_field f ON f.tenant_id = m.tenant_id AND f.code = 'work_order_review_result' AND f.deleted = false
WHERE m.code = 'work_order_review' AND m.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.tenant_id = m.tenant_id AND a.model_id = m.id AND a.field_code = 'work_order_review_result'
        AND a.deleted = false);

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code, field_source, target_entity_type, sort, required,
    creator, create_time, updater, update_time, deleted, tenant_id)
SELECT m.id, f.id, m.code, f.code, 'LIBRARY', 'alarm', 91, false,
       'flyway-v316', CURRENT_TIMESTAMP, 'flyway-v316', CURRENT_TIMESTAMP, false, m.tenant_id
FROM dynamic_model m
JOIN dynamic_field f ON f.tenant_id = m.tenant_id AND f.code = 'work_order_source_alarm' AND f.deleted = false
WHERE m.code = 'work_order_review' AND m.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.tenant_id = m.tenant_id AND a.model_id = m.id AND a.field_code = 'work_order_source_alarm'
        AND a.deleted = false);

-- D. 工单业务操作（有 work_order 目录的租户）
WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('create', '新建', '', '', '',
     '[]'::jsonb, '[]'::jsonb,
     '[
{"rule":"user_in_team","field":"work_order_assignee","teamField":"work_order_team","whenFilled":["work_order_assignee"],"message":"只能指定这个班组里的人"},
{"rule":"required","field":"work_order_plan_end","whenFilled":["work_order_plan_start"],"message":"计划开始和计划结束要一起填"},
{"rule":"required","field":"work_order_plan_start","whenFilled":["work_order_plan_end"],"message":"计划开始和计划结束要一起填"},
{"rule":"unique","fields":["work_order_source_alarm","model_id"],"whenFilled":["work_order_source_alarm"],"message":"这条告警已经有同型号工单"}
]'::jsonb,
     '[{"rule":"set_value","field":"work_order_status","value":"DISPATCHED"}]'::jsonb,
     '新建工单 {操作人}', '', '', 0),
    ('claim', '领走', 'work_order_status', 'DISPATCHED', '',
     '[]'::jsonb, '[]'::jsonb,
     '[{"rule":"user_in_team","field":"work_order_assignee","teamField":"work_order_team","message":"只能领本班组的单"}]'::jsonb,
     '[{"rule":"set_current_user","field":"work_order_assignee"}]'::jsonb,
     '已由{操作人}领走', 'work-order-center,work-order-execute', 'maintain', 1),
    ('assign', '指定', 'work_order_status', 'DISPATCHED', '',
     '[{"field":"work_order_assignee","required":true}]'::jsonb, '[]'::jsonb,
     '[{"rule":"user_in_team","field":"work_order_assignee","teamField":"work_order_team","message":"只能指定这个班组里的人"}]'::jsonb,
     '[]'::jsonb,
     '已指定执行人', 'work-order-center', 'maintain', 2),
    ('release', '退回', 'work_order_status', 'DISPATCHED', '',
     '[]'::jsonb, '[]'::jsonb,
     '[{"rule":"field_is_current_user","field":"work_order_assignee","message":"只有执行人可以退回"}]'::jsonb,
     '[{"rule":"set_value","field":"work_order_assignee","value":""}]'::jsonb,
     '执行人已退回', 'work-order-center,work-order-execute', 'maintain', 3),
    ('start', '开工', 'work_order_status', 'DISPATCHED', 'IN_PROGRESS',
     '[]'::jsonb, '[]'::jsonb,
     '[{"rule":"field_is_current_user","field":"work_order_assignee","message":"只有执行人可以开工"}]'::jsonb,
     '[{"rule":"set_now","field":"work_order_actual_start"}]'::jsonb,
     '已开始维修', 'work-order-execute', 'maintain', 4),
    ('complete', '完工', 'work_order_status', 'IN_PROGRESS', 'COMPLETED',
     '[{"field":"work_order_cause","required":false},{"field":"work_order_remedy","required":false},{"field":"work_order_labor_hours","required":false},{"field":"work_order_review_result","required":false}]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"field_is_current_user","field":"work_order_assignee","message":"只有执行人可以完工"},
{"rule":"required","field":"work_order_cause","whenFilled":["work_order_repair_request"],"message":"请填写故障原因"},
{"rule":"required","field":"work_order_remedy","whenFilled":["work_order_repair_request"],"message":"请填写处理措施"},
{"rule":"required","field":"work_order_review_result","whenFilled":["work_order_source_alarm"],"message":"请选择复核结果"}
]'::jsonb,
     '[
{"rule":"set_now","field":"work_order_actual_finish"},
{"rule":"update_linked_record","catalog":"alarm","idField":"work_order_source_alarm","whenFilled":["work_order_source_alarm","work_order_review_result"],"skipWhen":{"alarm_review_status":"已复核"},"set":{"alarm_review_status":"已复核","alarm_handling_status":"已处理"},"appendTrace":"alarm_handling_trace","traceLine":"$field:work_order_review_result"}
]'::jsonb,
     '维修已完工', 'work-order-execute', 'maintain', 5)
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'work_order'
    UNION SELECT 1
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'work_order', defs.operation_code, defs.operation_name, defs.state_field, defs.from_states, defs.to_state,
       defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects, defs.log_template,
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v316', 'flyway-v316', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'work_order' AND own.operation_code = defs.operation_code);
