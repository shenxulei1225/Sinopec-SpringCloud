-- 亡人、火灾爆炸：没有这个条件时主链照常。有这个条件时主链照走，同时再报集团公司应急值班室。
-- 删掉「不符合」终点。原时限仍挂在 scene-company-fatal 上，线改到集团值班室。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{information_report_flow}',
        jsonb_build_object(
                'nodes', (
                    SELECT COALESCE(jsonb_agg(node ORDER BY ord), '[]'::jsonb)
                    FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'nodes')
                        WITH ORDINALITY AS nodes(node, ord)
                    WHERE node->>'id' <> 'end-fatal'
                ),
                'edges', (
                    SELECT COALESCE(jsonb_agg(
                        CASE
                            WHEN edge->>'id' = 'scene-company-fatal' THEN
                                jsonb_set(
                                    jsonb_set(edge, '{target}', to_jsonb('groupDuty'::text)),
                                    '{label}',
                                    to_jsonb('5分钟内同时上报'::text))
                            ELSE edge
                        END
                        ORDER BY ord), '[]'::jsonb)
                    FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges')
                        WITH ORDINALITY AS edges(edge, ord)
                    WHERE edge->>'id' <> 'judge-fatal-no'
                )
        ),
        true)
WHERE plan.id IN (11, 12)
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NOT NULL;
