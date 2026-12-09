-- 公共文化预案的现场工作组只写了一次。原文写明它不是常设机构。
-- 启动 II 级（公司级）后，才由领导小组指令成立。组长是领导小组组长，或由组长指定。
-- 四个响应等级现在各有一份相同的框。每一份都写上同一句成立说明。
-- 架构图读 mark。详情读 activate、leader。后期按 standing = false 和 activate 判断要不要成立这一组。
-- 所属单位现场应急指挥部不是这一组，不写。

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
                            WHEN group_row->>'name' = '现场工作组' THEN group_row || jsonb_build_object(
                                'formation', jsonb_build_object(
                                    'standing', false,
                                    'mark', '非常设，II级启动后成立',
                                    'activate', '启动 II 级（公司级）后，由领导小组指令成立',
                                    'leader', '组长是领导小组组长，或由组长指定'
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
WHERE plan.id = 13
  AND plan.name = '公共文化场所及文化活动突发事件专项应急预案';
