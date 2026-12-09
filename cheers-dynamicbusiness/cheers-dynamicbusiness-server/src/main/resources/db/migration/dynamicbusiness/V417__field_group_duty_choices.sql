-- 现场工作组的职务改成四项：组长、副组长、有关人员、专家。
-- 组长和副组长各一条。有关人员和专家可以再加。
-- 原来把「有关人员」写在副组长的人员格，「专家」写在成员的人员格。这里拆成各自的职务。
-- 人员句子去掉。职务名同时写在席位名上，读席位时不会把这一行丢掉。
-- 已经改成这四项的组不再改，避免把后来加的有关人员、专家收成一条。

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
    plan.custom_fields,
    '{command_org_template,levels}',
    (
        SELECT jsonb_agg(
            jsonb_set(
                level_row,
                '{groups}',
                (
                    SELECT jsonb_agg(
                        CASE
                            WHEN group_row->>'name' = '现场工作组'
                             AND EXISTS (
                                 SELECT 1
                                 FROM jsonb_array_elements(group_row->'seats') AS seat_row
                                 WHERE seat_row->>'role' = '成员'
                                    OR seat_row->>'postName' IS DISTINCT FROM seat_row->>'role'
                             )
                            THEN jsonb_set(
                                group_row,
                                '{seats}',
                                jsonb_build_array(
                                    jsonb_build_object('role', '组长', 'postName', '组长'),
                                    jsonb_build_object('role', '副组长', 'postName', '副组长'),
                                    jsonb_build_object('role', '有关人员', 'postName', '有关人员'),
                                    jsonb_build_object('role', '专家', 'postName', '专家')
                                )
                            )
                            ELSE group_row
                        END
                    )
                    FROM jsonb_array_elements(level_row->'groups') AS group_row
                )
            )
        )
        FROM jsonb_array_elements(plan.custom_fields->'command_org_template'->'levels') AS level_row
    )
)
WHERE plan.custom_fields->'command_org_template'->'levels' IS NOT NULL
  AND EXISTS (
      SELECT 1
      FROM jsonb_array_elements(plan.custom_fields->'command_org_template'->'levels') AS level_row,
           jsonb_array_elements(level_row->'groups') AS group_row
      WHERE group_row->>'name' = '现场工作组'
  );
