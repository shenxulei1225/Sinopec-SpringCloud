-- 四条抢修用的标准作业流程。每一步只引用已经建好的标准作业，不抄步骤正文。
-- 管道泄漏：开挖、焊接、焊缝检测、应力检测。
-- 天然气泄漏：站场放空、氮气置换、开挖、焊接、焊缝检测。动火排在放空和置换之后。
-- 换管吊装：开挖、吊装、焊接、焊缝检测。
-- 进罐检查：只引用油罐进罐检查。
-- 回填留在开挖作业里，不另排一项。没有标准作业表或流程型号的租户不写。
SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v381_put_repair_process(
    p_tenant bigint,
    p_model bigint,
    p_code text,
    p_name text,
    p_attrs jsonb,
    p_steps text[]
) RETURNS void
LANGUAGE plpgsql
AS $$
DECLARE
    v_work_table text;
    v_sop_table text;
    v_i int;
    v_work_id bigint;
    v_work_name text;
    v_step text;
    v_prev text;
    v_nodes jsonb := '[]'::jsonb;
    v_flow_nodes jsonb := '[]'::jsonb;
    v_edges jsonb := '[]'::jsonb;
    v_sop_id bigint;
BEGIN
    v_work_table := 'ent_standard_work_t' || p_tenant::text;
    v_sop_table := 'ent_sop_t' || p_tenant::text;
    v_prev := NULL;
    FOR v_i IN 1 .. coalesce(array_length(p_steps, 1), 0) LOOP
        v_step := p_steps[v_i];
        EXECUTE format(
            'SELECT id, name FROM dynamicbusiness.%I WHERE tenant_id = $1 AND code = $2 AND deleted = false ORDER BY id LIMIT 1',
            v_work_table
        ) INTO v_work_id, v_work_name USING p_tenant, v_step;
        IF v_work_id IS NULL THEN
            RAISE EXCEPTION '标准作业不存在: %', v_step;
        END IF;
        v_nodes := v_nodes || jsonb_build_array(jsonb_build_object(
            'nodeKey', 'work-' || v_step,
            'order', v_i,
            'parentNodeKey', NULL,
            'hangTypeCode', 'standard_work',
            'refCode', v_step,
            'refId', v_work_id,
            'title', v_work_name
        ));
        v_flow_nodes := v_flow_nodes || jsonb_build_array(jsonb_build_object(
            'id', 'work-' || v_step,
            'label', v_work_name
        ));
        IF v_prev IS NOT NULL THEN
            v_edges := v_edges || jsonb_build_array(jsonb_build_object(
                'from', 'work-' || v_prev,
                'to', 'work-' || v_step
            ));
        END IF;
        v_prev := v_step;
    END LOOP;

    EXECUTE format(
        'SELECT id FROM dynamicbusiness.%I WHERE tenant_id = $1 AND code = $2 AND deleted = false ORDER BY id LIMIT 1',
        v_sop_table
    ) INTO v_sop_id USING p_tenant, p_code;

    IF v_sop_id IS NULL THEN
        EXECUTE format(
            'INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, sort, status,
                publish_status, procedure_kind, attrs, step_tree_json, flow_graph_json,
                creator, updater, deleted
             ) VALUES (
                $1, ''sop'', $2, $3, $4, 0, 1,
                ''PUBLISHED'', ''repair'', $5, $6, $7,
                ''1'', ''1'', false
             )',
            v_sop_table
        ) USING p_tenant, p_model, p_name, p_code, p_attrs,
            jsonb_build_object('version', 1, 'nodes', v_nodes),
            jsonb_build_object('nodes', v_flow_nodes, 'edges', v_edges);
    ELSE
        EXECUTE format(
            'UPDATE dynamicbusiness.%I SET
                name = $2,
                publish_status = ''PUBLISHED'',
                procedure_kind = ''repair'',
                attrs = $3,
                step_tree_json = $4,
                flow_graph_json = $5,
                updater = ''1'',
                update_time = CURRENT_TIMESTAMP
             WHERE id = $1',
            v_sop_table
        ) USING v_sop_id, p_name, p_attrs,
            jsonb_build_object('version', 1, 'nodes', v_nodes),
            jsonb_build_object('nodes', v_flow_nodes, 'edges', v_edges);
    END IF;
END;
$$;

DO $$
DECLARE
    v_tenant bigint;
    v_model bigint;
    v_sop_table text;
    v_work_table text;
BEGIN
    FOR v_tenant IN
        SELECT tenant_id
        FROM dynamic_entity_type
        WHERE code = 'sop' AND deleted = false
    LOOP
        v_sop_table := 'ent_sop_t' || v_tenant::text;
        v_work_table := 'ent_standard_work_t' || v_tenant::text;
        IF to_regclass('dynamicbusiness.' || v_sop_table) IS NULL
           OR to_regclass('dynamicbusiness.' || v_work_table) IS NULL THEN
            CONTINUE;
        END IF;
        SELECT id INTO v_model
        FROM dynamic_model
        WHERE tenant_id = v_tenant AND code = 'sop' AND deleted = false
        ORDER BY id
        LIMIT 1;
        IF v_model IS NULL THEN
            CONTINUE;
        END IF;

        PERFORM dynamicbusiness.v381_put_repair_process(
            v_tenant, v_model, 'sop-repair-pipe-leak', '管道泄漏抢修',
            '{"medium":"油","lift":false,"confined":false}'::jsonb,
            ARRAY['standard-work-excavate','standard-work-weld','standard-work-weld-inspect','standard-work-stress']
        );
        PERFORM dynamicbusiness.v381_put_repair_process(
            v_tenant, v_model, 'sop-repair-gas-leak', '天然气泄漏抢修',
            '{"medium":"气","lift":false,"confined":false}'::jsonb,
            ARRAY['standard-work-gas-vent','standard-work-n2-purge','standard-work-excavate','standard-work-weld','standard-work-weld-inspect']
        );
        PERFORM dynamicbusiness.v381_put_repair_process(
            v_tenant, v_model, 'sop-repair-pipe-lift', '换管吊装',
            '{"medium":"油","lift":true,"confined":false}'::jsonb,
            ARRAY['standard-work-excavate','standard-work-lift','standard-work-weld','standard-work-weld-inspect']
        );
        PERFORM dynamicbusiness.v381_put_repair_process(
            v_tenant, v_model, 'sop-repair-tank-entry', '进罐检查',
            '{"medium":"","lift":false,"confined":true}'::jsonb,
            ARRAY['standard-work-tank-entry']
        );
    END LOOP;
END;
$$;

DROP FUNCTION IF EXISTS dynamicbusiness.v381_put_repair_process(bigint, bigint, text, text, jsonb, text[]);
