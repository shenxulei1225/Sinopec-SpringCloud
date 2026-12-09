-- 公共卫生、车辆交通：质量安全环保部的主链继续到公司应急领导小组。
-- Ⅲ级及以上的集团上报从公司应急领导小组往下走。
-- Ⅱ级「立即上报」仍是加报，不再是到达公司领导小组的唯一一条线。
-- 不新增时限。三处并排不变。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{information_report_flow,edges}',
        (
            SELECT COALESCE(jsonb_agg(piece ORDER BY ord, sub), '[]'::jsonb)
            FROM (
                SELECT edge.ord, 0 AS sub, edge.edge AS piece
                FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges')
                    WITH ORDINALITY AS edge(edge, ord)
                WHERE edge.edge->>'id' <> 'quality-company'
                UNION ALL
                SELECT edge.ord, 1 AS sub,
                    jsonb_build_object(
                            'id', 'quality-company',
                            'source', 'quality',
                            'target', 'company',
                            'side', 'down',
                            'label', '',
                            'reports', '[]'::jsonb) AS piece
                FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges')
                    WITH ORDINALITY AS edge(edge, ord)
                WHERE edge.edge->>'id' = 'quality-organs'
            ) AS rebuilt
        ),
        true)
WHERE plan.id IN (11, 12)
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NOT NULL
  AND EXISTS (
      SELECT 1
      FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges') AS edge
      WHERE edge->>'id' = 'quality-organs')
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(plan.custom_fields->'information_report_flow'->'edges') AS edge
      WHERE edge->>'source' = 'quality'
        AND edge->>'target' = 'company');
