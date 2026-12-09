-- 指挥图只认已经写下的连线。还没有 links 的等级，按当时的上下级和支持线收成连线，只做这一次。
-- 流程图上挂在进入预警、进入应急响应后面的事项框，不再另存句子。句子改由步骤页签读出。
SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v362_command_links(groups jsonb)
RETURNS jsonb
LANGUAGE plpgsql
AS $$
DECLARE
    box jsonb;
    known jsonb;
    links jsonb := '[]'::jsonb;
    parent_id text;
    attach text;
    line_kind text;
    box_id text;
    target_id text;
    serial integer := 0;
BEGIN
    SELECT COALESCE(jsonb_agg(item->>'id'), '[]'::jsonb)
      INTO known
      FROM jsonb_array_elements(COALESCE(groups, '[]'::jsonb)) AS item;

    FOR box IN SELECT value FROM jsonb_array_elements(COALESCE(groups, '[]'::jsonb))
    LOOP
        box_id := COALESCE(box->>'id', '');
        parent_id := COALESCE(box->>'parentId', '');
        attach := COALESCE(box->>'attach', '');
        line_kind := CASE WHEN box->>'line' = 'support' THEN 'support' ELSE 'lead' END;
        IF parent_id <> '' AND known ? parent_id AND box_id <> '' AND box_id <> parent_id THEN
            IF attach IN ('row-left', 'row-right') AND line_kind = 'support' THEN
                links := links || jsonb_build_array(jsonb_build_object(
                    'id', 'm' || serial, 'sourceId', box_id, 'targetId', parent_id, 'kind', 'support'));
            ELSE
                links := links || jsonb_build_array(jsonb_build_object(
                    'id', 'm' || serial, 'sourceId', parent_id, 'targetId', box_id, 'kind', line_kind));
            END IF;
            serial := serial + 1;
        END IF;
        IF jsonb_typeof(box->'supportTo') = 'array' THEN
            FOR target_id IN SELECT jsonb_array_elements_text(box->'supportTo')
            LOOP
                IF target_id <> '' AND target_id <> box_id AND known ? target_id
                   AND NOT EXISTS (
                       SELECT 1 FROM jsonb_array_elements(links) AS link
                       WHERE link->>'sourceId' = box_id
                         AND link->>'targetId' = target_id
                         AND link->>'kind' = 'support'
                   ) THEN
                    links := links || jsonb_build_array(jsonb_build_object(
                        'id', 'm' || serial, 'sourceId', box_id, 'targetId', target_id, 'kind', 'support'));
                    serial := serial + 1;
                END IF;
            END LOOP;
        END IF;
    END LOOP;
    RETURN links;
END;
$$;

DO $$
DECLARE
    plan_table text;
BEGIN
    FOREACH plan_table IN ARRAY ARRAY['ent_emergentcy_plan_t1', 'ent_emergentcy_plan_t123']
    LOOP
        EXECUTE format($sql$
            UPDATE dynamicbusiness.%1$I AS plan
            SET custom_fields = jsonb_set(
                    plan.custom_fields,
                    '{command_org_template,levels}',
                    (
                        SELECT jsonb_agg(
                                   CASE
                                       WHEN level.value ? 'links' THEN level.value
                                       ELSE jsonb_set(
                                           level.value,
                                           '{links}',
                                           dynamicbusiness.v362_command_links(COALESCE(level.value->'groups', '[]'::jsonb)),
                                           true)
                                   END
                                   ORDER BY level.ordinality)
                        FROM jsonb_array_elements(plan.custom_fields->'command_org_template'->'levels')
                            WITH ORDINALITY AS level(value, ordinality)
                    ),
                    true),
                updater = 'V362',
                update_time = CURRENT_TIMESTAMP
            WHERE plan.deleted = false
              AND jsonb_typeof(plan.custom_fields->'command_org_template'->'levels') = 'array'
              AND EXISTS (
                  SELECT 1
                  FROM jsonb_array_elements(plan.custom_fields->'command_org_template'->'levels') AS level
                  WHERE NOT (level ? 'links')
              )
        $sql$, plan_table);

        EXECUTE format($sql$
            UPDATE dynamicbusiness.%1$I AS plan
            SET custom_fields = jsonb_set(
                    plan.custom_fields,
                    '{response_flow_graph,nodes}',
                    (
                        SELECT jsonb_agg(
                                   CASE
                                       WHEN node.value->>'kind' = 'list'
                                        AND EXISTS (
                                            SELECT 1
                                            FROM jsonb_array_elements(COALESCE(plan.custom_fields->'response_flow_graph'->'edges', '[]'::jsonb)) AS edge,
                                                 jsonb_array_elements(plan.custom_fields->'response_flow_graph'->'nodes') AS src
                                            WHERE edge->>'target' = node.value->>'id'
                                              AND src->>'id' = edge->>'source'
                                              AND src->>'stage' IN ('warning', 'response')
                                        )
                                       THEN jsonb_set(node.value, '{items}', '[]'::jsonb, true)
                                       ELSE node.value
                                   END
                                   ORDER BY node.ordinality)
                        FROM jsonb_array_elements(plan.custom_fields->'response_flow_graph'->'nodes')
                            WITH ORDINALITY AS node(value, ordinality)
                    ),
                    true),
                updater = 'V362',
                update_time = CURRENT_TIMESTAMP
            WHERE plan.deleted = false
              AND jsonb_typeof(plan.custom_fields->'response_flow_graph'->'nodes') = 'array'
              AND EXISTS (
                  SELECT 1
                  FROM jsonb_array_elements(plan.custom_fields->'response_flow_graph'->'nodes') AS node,
                       jsonb_array_elements(COALESCE(plan.custom_fields->'response_flow_graph'->'edges', '[]'::jsonb)) AS edge,
                       jsonb_array_elements(plan.custom_fields->'response_flow_graph'->'nodes') AS src
                  WHERE node->>'kind' = 'list'
                    AND edge->>'target' = node->>'id'
                    AND src->>'id' = edge->>'source'
                    AND src->>'stage' IN ('warning', 'response')
                    AND jsonb_array_length(COALESCE(node->'items', '[]'::jsonb)) > 0
              )
        $sql$, plan_table);
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v362_command_links(jsonb);
