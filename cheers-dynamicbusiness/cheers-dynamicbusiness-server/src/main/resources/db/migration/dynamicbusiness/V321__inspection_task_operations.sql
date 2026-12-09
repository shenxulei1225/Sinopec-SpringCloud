-- 巡检任务 / 巡检执行账接到业务操作。
-- 有 task 或 task_record_patrol / task_excution_record 目录的租户写入；INSERT NOT EXISTS 幂等。
-- 管理状态权威字段 manage_status；执行状态权威字段 execution_status。
-- 禁止按中文名找字段。不改 V314–V320。
SET search_path TO dynamicbusiness;

-- A. 底座任务目录：管理状态（草稿 / 已启用 / 已停用）
WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('create', '新建草稿', '', '', '',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '[{"rule":"set_value","field":"manage_status","value":"draft"}]'::jsonb,
     '新建巡检任务草稿', '', '', 0),
    ('publish_generate', '生成并启用', 'manage_status', 'draft,disabled,enabled', 'enabled',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '已生成并启用', '', '', 1),
    ('abort_disable', '停用', 'manage_status', 'enabled,draft', 'disabled',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '已停用', 'inspection-task', 'enable', 2),
    ('rollback_draft', '回退草稿', 'manage_status', 'enabled,disabled,draft', 'draft',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '已回退为草稿', '', '', 3),
    ('delete', '删除', '', '', '',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '已删除巡检任务', 'inspection-task', 'maintain', 4)
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'task'
    UNION SELECT 1
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'task', defs.operation_code, defs.operation_name, defs.state_field, defs.from_states, defs.to_state,
       defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects, defs.log_template,
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v321', 'flyway-v321', tenants.tenant_id
FROM defs
CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'task' AND own.operation_code = defs.operation_code);

-- B. 巡检执行账目录（目录编码）与底座执行账（存储编码）各写一份，读写都认。
WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('create', '新建待执行', '', '', '',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '[{"rule":"set_value","field":"execution_status","value":"pending"}]'::jsonb,
     '新建待执行账', '', '', 0),
    ('cancel_pending', '取消待执行', 'execution_status', 'pending', 'cancelled',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '已取消待执行', 'inspection-task', 'maintain', 1),
    ('start_run', '开始执行', 'execution_status', 'pending', 'in_progress',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '已开始执行', '', '', 2),
    ('complete_run', '完成执行', 'execution_status', 'in_progress', 'completed',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '执行已完成', '', '', 3),
    ('mark_fault', '记为故障', 'execution_status', 'in_progress', 'fault',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '执行记为故障', '', '', 4),
    ('mark_failed', '记为失败', 'execution_status', 'in_progress,pending', 'failed',
     '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
     '执行记为失败', '', '', 5)
), catalogs(entity_type_code) AS (
    VALUES ('task_record_patrol'), ('task_excution_record')
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code IN ('task_record_patrol', 'task_excution_record')
    UNION SELECT 1
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT catalogs.entity_type_code, defs.operation_code, defs.operation_name, defs.state_field,
       defs.from_states, defs.to_state,
       defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects, defs.log_template,
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v321', 'flyway-v321', tenants.tenant_id
FROM defs
CROSS JOIN catalogs
CROSS JOIN tenants
WHERE (
    tenants.tenant_id = 1
    OR EXISTS (
        SELECT 1 FROM dynamic_entity_type et
        WHERE et.deleted = false AND et.tenant_id = tenants.tenant_id
          AND et.code = catalogs.entity_type_code
    )
)
AND NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = catalogs.entity_type_code
      AND own.operation_code = defs.operation_code);
