-- 应急指挥会上可以加的动作。步骤原文仍只给人看。
-- 召开会议、事态评估、听取专家建议、制定抢修方案可以同时做，不等人到现场。
-- 赶赴现场记下派谁。抵达现场另记谁已经到。协调指挥抢险才触发这一次抢维。
-- 只在已经有「人工动作」型号的租户写入。没有这个型号不新建型号。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, description, options, source, status, tenant_id,
    creator, updater, deleted, governance_status
)
SELECT v.code, v.name, v.field_type, v.description, v.options, 'CUSTOM', 1, catalog.tenant_id,
       'V387', 'V387', false, 'COMPANY'
FROM dynamic_entity_type catalog
JOIN dynamic_model manual
  ON manual.tenant_id = catalog.tenant_id
 AND manual.code = 'action_manual'
 AND manual.deleted = false
CROSS JOIN (VALUES
    ('ec_meeting_name', '会议名称', 'STRING', '这次会议叫什么。', NULL),
    ('ec_meeting_at', '会议时间', 'DATETIME', '这次会议开始的时间。', NULL),
    ('ec_meeting_attendee_ids', '参会人员', 'JSON', '参加这次会议的人。每项是用户目录的人员编号。', NULL),
    ('ec_meeting_topic', '会议议题', 'TEXT', '这次会议要议的事项。决定本身另记在对应动作上。', NULL),
    ('ec_assessment_participant_ids', '参加评估的人', 'JSON', '参加这次事态评估的人和专家。每项是用户目录的人员编号。', NULL),
    ('ec_assessment_department', '参加评估的部门', 'STRING', '参加这次评估的部门。可以和现场不是同一处。', NULL),
    ('ec_incident_overview', '事故概况', 'LONG_TEXT', '这次事故现在了解到的情况。', NULL),
    ('ec_incident_risk', '风险判断', 'LONG_TEXT', '这次事故的风险和可能扩大的后果。', NULL),
    ('ec_assessment_at', '评估时间', 'DATETIME', '这次评估写下的时间。', NULL),
    ('ec_expert_ids', '专家', 'JSON', '这次听取建议的专家。每项是用户目录的人员编号。', NULL),
    ('ec_expert_place', '专家所在地点', 'STRING', '专家提出建议时所在的地点。可以不是事发现场。', NULL),
    ('ec_expert_advice', '专家建议', 'LONG_TEXT', '专家对处置和方案提出的意见。', NULL),
    ('ec_scheme_medium', '介质', 'STRING', '这次抢修的介质。填油或气。进罐时可以空着。', NULL),
    ('ec_scheme_needs_lift', '是否换管吊装', 'BOOLEAN', '这次要换管吊装时为真。', NULL),
    ('ec_scheme_needs_tank_entry', '是否进罐', 'BOOLEAN', '这次是进罐检查时为真。', NULL),
    ('ec_scheme_drafter_ids', '制定方案的人', 'JSON', '制定这次方案的部门和专家。每项是用户目录的人员编号。', NULL),
    ('ec_scheme_summary', '方案要点', 'LONG_TEXT', '这次方案要处理什么。作业顺序在选用抢修流程时再抄。', NULL),
    ('ec_dispatch_person_ids', '派出人员', 'JSON', '决定派去现场的人。每项是用户目录的人员编号。', NULL),
    ('ec_dispatch_at', '出发时间', 'DATETIME', '这批人出发的时间。', NULL),
    ('ec_dispatch_purpose', '现场任务', 'TEXT', '这批人到现场承担的事。', NULL),
    ('ec_arrival_person_ids', '已抵达人员', 'JSON', '已经到达现场的人。每项是用户目录的人员编号。', NULL),
    ('ec_arrival_at', '抵达时间', 'DATETIME', '这批人到达现场的时间。', NULL),
    ('ec_rescue_commander_ids', '现场指挥', 'JSON', '负责协调指挥抢险的人。每项是用户目录的人员编号。', NULL),
    ('ec_rescue_brief', '抢维事项', 'TEXT', '这一次抢维要处理的事。点这个动作才开始抢维。', NULL)
) AS v(code, name, field_type, description, options)
WHERE catalog.code = 'action'
  AND catalog.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_field own
      WHERE own.tenant_id = catalog.tenant_id
        AND own.code = v.code
        AND own.deleted = false
  );

CREATE OR REPLACE FUNCTION dynamicbusiness.v387_put_command_action(
    p_tenant bigint,
    p_model bigint,
    p_code text,
    p_name text,
    p_sort integer,
    p_slots jsonb
) RETURNS void
LANGUAGE plpgsql
AS $$
DECLARE
    v_table text := 'ent_action_t' || p_tenant::text;
    v_action_id bigint;
BEGIN
    EXECUTE format(
        'SELECT id FROM dynamicbusiness.%I WHERE tenant_id = $1 AND code = $2 AND deleted = false ORDER BY id LIMIT 1',
        v_table
    ) INTO v_action_id USING p_tenant, p_code;
    IF v_action_id IS NULL THEN
        EXECUTE format(
            'INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, sort, status,
                execution_means, action_domain, param_slots_json, child_action_ids_json,
                is_composite, creator, updater, deleted
             ) VALUES (
                $1, ''action'', $2, $3, $4, $5, 1,
                ''["MANUAL"]''::jsonb, ''MANUAL'', $6, ''[]''::jsonb,
                false, ''V387'', ''V387'', false
             )',
            v_table
        ) USING p_tenant, p_model, p_name, p_code, p_sort, p_slots;
    ELSE
        EXECUTE format(
            'UPDATE dynamicbusiness.%I SET
                name = $2,
                model_id = $3,
                sort = $4,
                status = 1,
                execution_means = ''["MANUAL"]''::jsonb,
                action_domain = ''MANUAL'',
                param_slots_json = $5,
                updater = ''V387'',
                update_time = CURRENT_TIMESTAMP
             WHERE id = $1',
            v_table
        ) USING v_action_id, p_name, p_model, p_sort, p_slots;
    END IF;
END;
$$;

DO $$
DECLARE
    v_tenant bigint;
    v_model bigint;
    v_table text;
BEGIN
    FOR v_tenant, v_model IN
        SELECT model.tenant_id, model.id
        FROM dynamic_model model
        WHERE model.code = 'action_manual' AND model.deleted = false
    LOOP
        v_table := 'ent_action_t' || v_tenant::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;
        PERFORM dynamicbusiness.v387_put_command_action(v_tenant, v_model, 'act-hold-meeting', '召开会议', 810,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_meeting_name","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_meeting_at","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_meeting_attendee_ids","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_meeting_topic","required":false,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v387_put_command_action(v_tenant, v_model, 'act-assess-situation', '事态评估', 820,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_assessment_at","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_assessment_participant_ids","required":false,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_assessment_department","required":false,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_incident_overview","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_incident_risk","required":true,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v387_put_command_action(v_tenant, v_model, 'act-hear-experts', '听取专家建议', 830,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_expert_ids","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_expert_place","required":false,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_expert_advice","required":true,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v387_put_command_action(v_tenant, v_model, 'act-draft-repair-scheme', '制定抢修方案', 840,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_scheme_drafter_ids","required":false,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_scheme_medium","required":false,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_scheme_needs_lift","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_scheme_needs_tank_entry","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_scheme_summary","required":true,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v387_put_command_action(v_tenant, v_model, 'act-dispatch-to-site', '相关人员赶赴现场', 850,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_dispatch_person_ids","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_dispatch_at","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_dispatch_purpose","required":false,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v387_put_command_action(v_tenant, v_model, 'act-arrive-on-site', '人员抵达现场', 860,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_arrival_person_ids","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_arrival_at","required":true,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v387_put_command_action(v_tenant, v_model, 'act-command-rescue', '协调指挥抢险', 870,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_rescue_commander_ids","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_rescue_brief","required":true,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
    END LOOP;
END;
$$;

DROP FUNCTION IF EXISTS dynamicbusiness.v387_put_command_action(bigint, bigint, text, text, integer, jsonb);
