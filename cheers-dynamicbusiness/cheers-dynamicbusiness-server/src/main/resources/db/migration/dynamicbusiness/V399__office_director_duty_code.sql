-- 专项应急领导小组办公室的职务是办公室主任。
-- 正文写办公室主任由管道工程部、LNG工程部主要负责人担任。
-- 席位显示办公室主任，人按这两个部门主要负责人的职务编号取，不把「主要负责人」当成职务名称。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{command_org_template,levels}',
        (
            SELECT jsonb_agg(replaced.level_json ORDER BY replaced.level_ord)
            FROM (
                SELECT
                    lvl.ord AS level_ord,
                    jsonb_set(lvl.level, '{groups}', (
                        SELECT jsonb_agg(
                            jsonb_set(g.grp, '{seats}', (
                                SELECT COALESCE(jsonb_agg(
                                    CASE seat.seat ->> 'postName'
                                        WHEN '管道工程部主要负责人' THEN jsonb_set(
                                            jsonb_set(seat.seat, '{postName}', '"办公室主任"'),
                                            '{dutyCode}', '"pipeline-principal"')
                                        WHEN 'LNG工程部主要负责人' THEN jsonb_set(
                                            jsonb_set(seat.seat, '{postName}', '"办公室主任"'),
                                            '{dutyCode}', '"lng-principal"')
                                        ELSE seat.seat
                                    END
                                    ORDER BY seat.ord
                                ), '[]'::jsonb)
                                FROM jsonb_array_elements(COALESCE(g.grp -> 'seats', '[]'::jsonb))
                                    WITH ORDINALITY AS seat(seat, ord)
                            ))
                            ORDER BY g.ord
                        )
                        FROM jsonb_array_elements(lvl.level -> 'groups') WITH ORDINALITY AS g(grp, ord)
                    )) AS level_json
                FROM jsonb_array_elements(plan.custom_fields #> '{command_org_template,levels}')
                    WITH ORDINALITY AS lvl(level, ord)
            ) AS replaced
        )
    )
WHERE plan.deleted = false
  AND plan.id IN (14, 15);
