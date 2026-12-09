-- 动作参数改成执行时要提供的信息。值按这一份预案落实，不把动作的目标写进参数。
-- 召开会议要提供应邀请的人员，人来自预案规定的相关人员。
-- 组成应急指挥领导小组要提供职务和人员。职务照预案席位，人员是这一起事件落实到该职务的人。
-- 只改已经有「人工动作」型号的租户。不新建型号。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, description, source, status, tenant_id,
    creator, updater, deleted, governance_status
)
SELECT v.code, v.name, 'JSON', v.description, 'CUSTOM', 1, catalog.tenant_id,
       'V388', 'V388', false, 'COMPANY'
FROM dynamic_entity_type catalog
JOIN dynamic_model manual
  ON manual.tenant_id = catalog.tenant_id
 AND manual.code = 'action_manual'
 AND manual.deleted = false
CROSS JOIN (VALUES
    ('ec_invitee_ids', '邀请人员', '预案规定要参加这次会议的相关人员。每项是用户目录的人员编号。'),
    ('ec_plan_posts', '职务', '预案规定的职务。每项是席位上的职务名称，照预案的说法。'),
    ('ec_plan_persons', '人员', '落实到这些职务的人。每项含职务和用户目录的人员编号。')
) AS v(code, name, description)
WHERE catalog.code = 'action'
  AND catalog.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_field own
      WHERE own.tenant_id = catalog.tenant_id
        AND own.code = v.code
        AND own.deleted = false
  );

CREATE OR REPLACE FUNCTION dynamicbusiness.v388_put_command_action(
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
                false, ''V388'', ''V388'', false
             )',
            v_table
        ) USING p_tenant, p_model, p_name, p_code, p_sort, p_slots;
    ELSE
        EXECUTE format(
            'UPDATE dynamicbusiness.%I SET
                name = $2,
                sort = $3,
                status = 1,
                execution_means = ''["MANUAL"]''::jsonb,
                action_domain = ''MANUAL'',
                param_slots_json = $4,
                updater = ''V388'',
                update_time = CURRENT_TIMESTAMP
             WHERE id = $1',
            v_table
        ) USING v_action_id, p_name, p_sort, p_slots;
    END IF;
END;
$$;

DO $$
DECLARE
    v_tenant bigint;
    v_model bigint;
    v_table text;
    v_posts jsonb := '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
        {"fieldCode":"ec_plan_posts","required":true,"valueSource":"USER","defaultValue":null},
        {"fieldCode":"ec_plan_persons","required":true,"valueSource":"USER","defaultValue":null}
    ]}]}'::jsonb;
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
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-form-command-group', '组成应急指挥领导小组', 800, v_posts);
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-hold-meeting', '召开会议', 810,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_invitee_ids","required":true,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-assess-situation', '事态评估', 820, v_posts);
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-hear-experts', '听取专家建议', 830, v_posts);
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-draft-repair-scheme', '制定抢修方案', 840,
            '{"version":2,"methods":[{"executionMeans":"MANUAL","fields":[
                {"fieldCode":"ec_plan_posts","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_plan_persons","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_scheme_medium","required":false,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_scheme_needs_lift","required":true,"valueSource":"USER","defaultValue":null},
                {"fieldCode":"ec_scheme_needs_tank_entry","required":true,"valueSource":"USER","defaultValue":null}
            ]}]}'::jsonb);
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-dispatch-to-site', '相关人员赶赴现场', 850, v_posts);
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-arrive-on-site', '人员抵达现场', 860, v_posts);
        PERFORM dynamicbusiness.v388_put_command_action(v_tenant, v_model, 'act-command-rescue', '协调指挥抢险', 870, v_posts);
    END LOOP;
END;
$$;

DROP FUNCTION IF EXISTS dynamicbusiness.v388_put_command_action(bigint, bigint, text, text, integer, jsonb);
