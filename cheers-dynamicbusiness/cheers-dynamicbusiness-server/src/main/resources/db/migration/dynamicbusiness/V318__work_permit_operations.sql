-- 作业许可业务操作。有 work_permit 目录的租户写入；INSERT NOT EXISTS 幂等。
-- 状态权威：草稿→审批中→已许可→已失效/已关闭。字段只认平台编码。
SET search_path TO dynamicbusiness;

WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('create', '新建', '', '', '',
     '[]'::jsonb, '[]'::jsonb,
     '[]'::jsonb,
     '[
{"rule":"set_value","field":"permit_status","value":"草稿"},
{"rule":"set_value","field":"permit_process_check","value":"未确认"},
{"rule":"set_value","field":"permit_environment_check","value":"未确认"},
{"rule":"set_value","field":"permit_qualification_check","value":"未确认"},
{"rule":"set_value","field":"permit_material_check","value":"未确认"},
{"rule":"set_value","field":"permit_safety_check","value":"未确认"}
]'::jsonb,
     '', '', '', 0),
    ('update', '修改', '', '', '',
     '[]'::jsonb, '[]'::jsonb,
     '[]'::jsonb,
     '[]'::jsonb,
     '', '', '', 1),
    ('submit', '提交审批', 'permit_status', '草稿', '审批中',
     '[]'::jsonb, '[]'::jsonb,
     '[
{"rule":"value_in","field":"permit_process_check","values":["已确认"],"message":"工艺条件须已确认"},
{"rule":"value_in","field":"permit_environment_check","values":["已确认"],"message":"环境条件须已确认"},
{"rule":"value_in","field":"permit_qualification_check","values":["已确认"],"message":"人员资质须已确认"},
{"rule":"value_in","field":"permit_material_check","values":["已确认"],"message":"物资设备须已确认"},
{"rule":"value_in","field":"permit_safety_check","values":["已确认"],"message":"安全措施须已确认"}
]'::jsonb,
     '[]'::jsonb,
     '已提交审批', 'work-permit', 'maintain', 2),
    ('reject', '驳回', 'permit_status', '审批中', '草稿',
     '[]'::jsonb,
     '[{"code":"remark","name":"驳回说明","required":false}]'::jsonb,
     '[]'::jsonb,
     '[{"rule":"copy_input","input":"remark","field":"description"}]'::jsonb,
     '已驳回', 'work-permit', 'maintain', 3),
    ('approve', '批准', 'permit_status', '审批中', '已许可',
     '[{"field":"permit_valid_until","required":true}]'::jsonb,
     '[]'::jsonb,
     '[]'::jsonb,
     '[]'::jsonb,
     '已批准', 'work-permit', 'maintain', 4),
    ('start', '确认开工', 'permit_status', '已许可', '已许可',
     '[]'::jsonb, '[]'::jsonb,
     '[
{"rule":"required","field":"permit_valid_until","message":"请先填写许可有效期"},
{"rule":"datetime_not_passed","field":"permit_valid_until","message":"许可已过期"}
]'::jsonb,
     '[{"rule":"set_now","field":"permit_started_at"}]'::jsonb,
     '已确认开工', 'work-permit', 'maintain', 5),
    ('fail_expire', '许可过期', 'permit_status', '已许可', '已失效',
     '[]'::jsonb, '[]'::jsonb,
     '[]'::jsonb,
     '[]'::jsonb,
     '许可已失效', 'work-permit', 'maintain', 6),
    ('close', '关闭许可', 'permit_status', '已许可', '已关闭',
     '[]'::jsonb,
     '[{"code":"restore_note","name":"恢复说明","required":true}]'::jsonb,
     '[{"rule":"required","field":"permit_started_at","message":"请先确认开工"}]'::jsonb,
     '[{"rule":"copy_input","input":"restore_note","field":"description"}]'::jsonb,
     '已关闭许可', 'work-permit', 'maintain', 7)
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'work_permit'
    UNION SELECT 1
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'work_permit', defs.operation_code, defs.operation_name, defs.state_field, defs.from_states, defs.to_state,
       defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects, defs.log_template,
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v318', 'flyway-v318', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'work_permit' AND own.operation_code = defs.operation_code);
