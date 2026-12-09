-- 信息上报的时限只追加事件脉络，不改事件阶段。
-- 起算点记下之后写截止和提醒主题。截止前有上报写按时。过了截止还没有上报写超时。
-- 页面上不出现这三个按钮，只给应急指挥服务的后台扫描调用。

WITH defs(operation_code, operation_name, from_states, kind, sort_no) AS (
    VALUES
        ('arm_report_due', '记下上报截止', '预警,响应中', 'report_due', 20),
        ('mark_report_on_time', '记下按时上报', '预警,响应中', 'report_on_time', 21),
        ('mark_report_overdue', '记下上报超时', '预警,响应中', 'report_overdue', 22)
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_entity_type
    WHERE deleted = FALSE AND code = 'emergency'
)
INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'emergency', defs.operation_code, defs.operation_name, 'event_status', defs.from_states, '',
       '[]'::jsonb,
       '[{"code":"level","name":"级别","required":true},{"code":"nodeKey","name":"步骤","required":true},{"code":"metricName","name":"指标名称","required":true},{"code":"limitMinutes","name":"时限分钟","required":true},{"code":"anchor","name":"起算","required":true},{"code":"deadline","name":"截止时刻","required":true},{"code":"subject","name":"提醒主题","required":true}]'::jsonb,
       '[]'::jsonb,
       jsonb_build_array(jsonb_build_object(
           'rule', 'append_list_item',
           'field', 'event_timeline',
           'kind', defs.kind,
           'fields', jsonb_build_array('level', 'nodeKey', 'metricName', 'limitMinutes', 'anchor', 'deadline', 'subject'),
           'rawFields', jsonb_build_array('formData'))),
       defs.operation_name, '', 'maintain', defs.sort_no,
       'flyway-v382', 'flyway-v382', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'emergency' AND own.operation_code = defs.operation_code);
