-- 默认「删除」可以选删除方式；巡检执行账的默认删除改成物理删除并连同步骤一起删。
-- 1. 业务操作表加删除方式列。空表示打删除标记；physical 表示从库里删掉这一行。只对默认「删除」行有意义。
-- 2. 巡检执行账目录（目录编码 task_record_patrol 与底座 task_excution_record 各一行）：
--    只有待执行的账能删；删时连同 task_execution_step 里 execution_record_id 指向它的步骤一起物理删除。
--    不写记录句子，删掉的账不留操作记录。
-- INSERT NOT EXISTS 幂等。不改已执行的迁移。
SET search_path TO dynamicbusiness;

ALTER TABLE dynamic_operation
    ADD COLUMN IF NOT EXISTS delete_mode VARCHAR(16) NOT NULL DEFAULT '';

COMMENT ON COLUMN dynamic_operation.delete_mode IS
    '默认「删除」的删除方式：空=打删除标记；physical=从库里删掉这一行，下级记录同样物理删除';

WITH catalogs(entity_type_code) AS (
    VALUES ('task_record_patrol'), ('task_excution_record')
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code IN ('task_record_patrol', 'task_excution_record')
    UNION SELECT 1
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    delete_mode, creator, updater, tenant_id)
SELECT catalogs.entity_type_code, 'delete', '删除', '', '', '',
       '[]'::jsonb, '[]'::jsonb,
       '[{"rule":"value_in","field":"execution_status","values":["pending"],"message":"只有待执行的账能删"}]'::jsonb,
       '[{"rule":"delete_child_records","catalog":"task_execution_step","linkField":"execution_record_id"}]'::jsonb,
       '', '', '', 9,
       'physical', 'flyway-v329', 'flyway-v329', tenants.tenant_id
FROM catalogs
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
      AND own.operation_code = 'delete');
