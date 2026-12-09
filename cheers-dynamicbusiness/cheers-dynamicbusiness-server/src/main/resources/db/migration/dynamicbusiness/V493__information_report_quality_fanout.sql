-- 公司应急值班室只通报质量安全环保部。
-- 质量安全环保部同时呈报专项应急领导小组、纪委办公室、机关其他相关部门，三处并排。
-- 去掉专项领导小组再转报公司应急领导小组的那一跳。Ⅱ级加报仍从质量安全环保部单独连到公司应急领导小组。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{information_report_flow}',
        jsonb_build_object(
                'nodes', (
                    SELECT COALESCE(jsonb_agg(node ORDER BY ord), '[]'::jsonb)
                        || jsonb_build_array(
                            jsonb_build_object(
                                    'id', 'discipline',
                                    'label', '公司纪委办公室（综合监督部）',
                                    'contactId', NULL,
                                    'kind', 'step'),
                            jsonb_build_object(
                                    'id', 'organs',
                                    'label', '机关其他相关部门',
                                    'contactId', NULL,
                                    'kind', 'step'))
                    FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'nodes')
                        WITH ORDINALITY AS nodes(node, ord)
                    WHERE node->>'id' NOT IN ('discipline', 'organs')
                ),
                'edges', (
                    SELECT COALESCE(jsonb_agg(piece ORDER BY ord, sub), '[]'::jsonb)
                    FROM (
                        SELECT edge.ord, 0 AS sub, edge.edge AS piece
                        FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges')
                            WITH ORDINALITY AS edge(edge, ord)
                        WHERE edge.edge->>'id' NOT IN ('special-company', 'quality-discipline', 'quality-organs')
                        UNION ALL
                        SELECT edge.ord, 1 AS sub,
                            jsonb_build_object(
                                    'id', 'quality-discipline',
                                    'source', 'quality',
                                    'target', 'discipline',
                                    'side', 'down',
                                    'label', '',
                                    'reports', '[]'::jsonb) AS piece
                        FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges')
                            WITH ORDINALITY AS edge(edge, ord)
                        WHERE edge.edge->>'id' = 'quality-special'
                        UNION ALL
                        SELECT edge.ord, 2 AS sub,
                            jsonb_build_object(
                                    'id', 'quality-organs',
                                    'source', 'quality',
                                    'target', 'organs',
                                    'side', 'down',
                                    'label', '',
                                    'reports', '[]'::jsonb) AS piece
                        FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges')
                            WITH ORDINALITY AS edge(edge, ord)
                        WHERE edge.edge->>'id' = 'quality-special'
                    ) AS rebuilt
                )
        ),
        true)
WHERE plan.id IN (11, 12)
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NOT NULL;
