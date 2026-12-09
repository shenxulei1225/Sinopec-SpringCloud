-- 共用形状 + 作业许可 BPM/通知 + 应急启动抄指挥班子效果。
-- 共用形状英文名 shared_shape；巡检两本执行账共用 execution_status 生命周期操作。
-- 不改 V314–V324。
SET search_path TO dynamicbusiness;

-- ---------- 1. 共用形状 ----------
CREATE TABLE IF NOT EXISTS dynamic_shared_shape (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(64)  NOT NULL,
    name        VARCHAR(128) NOT NULL,
    field_codes VARCHAR(512) NOT NULL DEFAULT '',
    creator     VARCHAR(64)  DEFAULT '',
    create_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updater     VARCHAR(64)  DEFAULT '',
    update_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    tenant_id   BIGINT       NOT NULL DEFAULT 0
);
COMMENT ON TABLE dynamic_shared_shape IS '共用形状：几本目录共有的字段形状，业务操作可挂在它上面供成员目录一起用';
COMMENT ON COLUMN dynamic_shared_shape.field_codes IS '这组共有字段编码，逗号分隔；成员目录应具备这些字段';

CREATE UNIQUE INDEX IF NOT EXISTS uk_dynamic_shared_shape
    ON dynamic_shared_shape (tenant_id, code)
    WHERE deleted = FALSE;

CREATE TABLE IF NOT EXISTS dynamic_shared_shape_member (
    id               BIGSERIAL PRIMARY KEY,
    shape_code       VARCHAR(64) NOT NULL,
    entity_type_code VARCHAR(64) NOT NULL,
    creator          VARCHAR(64) DEFAULT '',
    create_time      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updater          VARCHAR(64) DEFAULT '',
    update_time      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted          BOOLEAN     NOT NULL DEFAULT FALSE,
    tenant_id        BIGINT      NOT NULL DEFAULT 0
);
COMMENT ON TABLE dynamic_shared_shape_member IS '共用形状的成员目录';

CREATE UNIQUE INDEX IF NOT EXISTS uk_dynamic_shared_shape_member
    ON dynamic_shared_shape_member (tenant_id, shape_code, entity_type_code)
    WHERE deleted = FALSE;

ALTER TABLE dynamic_operation
    ADD COLUMN IF NOT EXISTS shared_shape_code VARCHAR(64) NOT NULL DEFAULT '';
COMMENT ON COLUMN dynamic_operation.shared_shape_code IS '非空时本行挂在共用形状上；entity_type_code 存形状编码；成员目录解析时并入';

-- 形状与成员（有执行账目录的租户 + 模板租户 1）
WITH tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code IN ('task_record_patrol', 'task_excution_record')
    UNION SELECT 1
)
INSERT INTO dynamic_shared_shape (code, name, field_codes, creator, updater, tenant_id)
SELECT 'patrol_execution', '巡检执行账生命周期', 'execution_status', 'flyway-v325', 'flyway-v325', tenants.tenant_id
FROM tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_shared_shape s
    WHERE s.deleted = FALSE AND s.tenant_id = tenants.tenant_id AND s.code = 'patrol_execution');

WITH tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code IN ('task_record_patrol', 'task_excution_record')
    UNION SELECT 1
), members(entity_type_code) AS (
    VALUES ('task_record_patrol'), ('task_excution_record')
)
INSERT INTO dynamic_shared_shape_member (shape_code, entity_type_code, creator, updater, tenant_id)
SELECT 'patrol_execution', members.entity_type_code, 'flyway-v325', 'flyway-v325', tenants.tenant_id
FROM tenants CROSS JOIN members
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_shared_shape_member m
    WHERE m.deleted = FALSE AND m.tenant_id = tenants.tenant_id
      AND m.shape_code = 'patrol_execution' AND m.entity_type_code = members.entity_type_code);

-- 把两本执行账上重复的生命周期操作收成形状一行（软删目录副本，插入形状行）
UPDATE dynamic_operation
SET deleted = TRUE, updater = 'flyway-v325', update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code IN ('task_record_patrol', 'task_excution_record')
  AND operation_code IN ('cancel_pending', 'start_run', 'complete_run', 'mark_fault', 'mark_failed');

WITH defs(operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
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
), tenants AS (
    SELECT DISTINCT tenant_id FROM dynamic_shared_shape
    WHERE deleted = FALSE AND code = 'patrol_execution'
)
INSERT INTO dynamic_operation (
    entity_type_code, shared_shape_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT 'patrol_execution', 'patrol_execution', defs.operation_code, defs.operation_name, defs.state_field,
       defs.from_states, defs.to_state, defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects,
       defs.log_template, defs.page_codes, defs.page_action, defs.sort_no,
       'flyway-v325', 'flyway-v325', tenants.tenant_id
FROM defs CROSS JOIN tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = 'patrol_execution' AND own.operation_code = defs.operation_code);

-- ---------- 2. 作业许可：提交带有效期 + 发起审批；批准挂通知动作 ----------
UPDATE dynamic_operation
SET editable_fields = '[{"field":"permit_valid_until","required":true}]'::jsonb,
    effects = '[
{"rule":"start_approval","processDefinitionKey":"work-permit-audit","instanceField":"permit_bpm_instance_id"}
]'::jsonb,
    updater = 'flyway-v325',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'work_permit'
  AND operation_code = 'submit';

UPDATE dynamic_operation
SET editable_fields = '[]'::jsonb,
    effects = '[
{"rule":"invoke_action","actionCode":"act-platform-notify-work-permit-approved","templateCode":"work_permit_approved"}
]'::jsonb,
    updater = 'flyway-v325',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'work_permit'
  AND operation_code = 'approve';

-- 平台通知动作（action_platform 型号；按租户物理表 ent_action_t{tenant}）
DO $$
DECLARE
    t bigint;
    model_id bigint;
    tbl text;
BEGIN
    FOR t IN
        SELECT DISTINCT tenant_id FROM dynamic_entity_type
        WHERE deleted = false AND code IN ('action', 'work_permit')
        UNION SELECT 1
    LOOP
        SELECT id INTO model_id FROM dynamic_model
        WHERE deleted = false AND tenant_id = t AND code = 'action_platform'
        LIMIT 1;
        IF model_id IS NULL THEN
            SELECT id INTO model_id FROM dynamic_model
            WHERE deleted = false AND tenant_id = t AND code = 'action'
            LIMIT 1;
        END IF;
        IF model_id IS NULL THEN
            CONTINUE;
        END IF;
        tbl := format('ent_action_t%s', t);
        IF to_regclass('dynamicbusiness.' || tbl) IS NULL THEN
            CONTINUE;
        END IF;
        EXECUTE format(
            'INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, status,
                execution_means, param_slots_json, creator, deleted
             )
             SELECT $1, ''action'', $2, ''作业许可已批准通知'', ''act-platform-notify-work-permit-approved'', 1,
                    ''["PLATFORM"]''::jsonb,
                    ''{"version":1,"fields":[{"fieldCode":"templateCode","required":true,"defaultValue":"work_permit_approved"}]}''::jsonb,
                    ''flyway-v325'', false
             WHERE NOT EXISTS (
                 SELECT 1 FROM dynamicbusiness.%I a
                 WHERE a.deleted = false AND a.tenant_id = $1
                   AND a.code = ''act-platform-notify-work-permit-approved'')',
            tbl, tbl)
        USING t, model_id;
    END LOOP;
END $$;

-- 站内信模板（public）
INSERT INTO public.system_notify_template (
    id, name, code, nickname, content, type, params, status, remark, creator, deleted)
SELECT nextval('public.system_notify_template_seq'),
       '作业许可已批准', 'work_permit_approved', '系统',
       '作业许可「{name}」已批准。', 2, '["name"]', 0, '业务操作 approve 后通知',
       'flyway-v325', false
WHERE NOT EXISTS (
    SELECT 1 FROM public.system_notify_template t
    WHERE t.deleted = false AND t.code = 'work_permit_approved');

-- ---------- 3. 应急启动：效果抄指挥班子 ----------
UPDATE dynamic_operation
SET effects = '[
{"rule":"copy_command_org_from_plan"},
{"rule":"append_event_timeline","kind":"start_plan","fields":["planId","level"]}
]'::jsonb,
    updater = 'flyway-v325',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = FALSE
  AND entity_type_code = 'emergency'
  AND operation_code = 'start_response';
