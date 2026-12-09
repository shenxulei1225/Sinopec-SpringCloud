-- 应急事件的业务操作改挂通用效果，动态数据管理不再认识应急。
-- 1. 追加事件脉络：append_event_timeline → append_list_item（字段 event_timeline），
--    保留原来的 kind、fields，另带 rawFields=formData（上报时原样记下表单内容，和原效果一致）。
-- 2. 启动响应抄指挥班子：copy_command_org_from_plan → 三条 copy_input_value。
--    指挥班子和当前预案状态由应急指挥服务算好，作为本次输入 commandOrg、currentPlanState 交过来；
--    级别 level 有值才写。
-- 所有租户的行一起改（开通时从已有行复制）。V323、V325 不改。

UPDATE dynamic_operation o
SET effects = (
        SELECT jsonb_agg(piece ORDER BY a.ord, b.sub)
        FROM jsonb_array_elements(o.effects) WITH ORDINALITY AS a(effect, ord)
        CROSS JOIN LATERAL jsonb_array_elements(
            CASE a.effect ->> 'rule'
                WHEN 'append_event_timeline' THEN jsonb_build_array(
                    (a.effect - 'rule')
                    || '{"rule":"append_list_item","field":"event_timeline","rawFields":["formData"]}'::jsonb)
                WHEN 'copy_command_org_from_plan' THEN '[
                    {"rule":"copy_input_value","field":"command_org","input":"commandOrg","required":true},
                    {"rule":"copy_input_value","field":"current_plan_state","input":"currentPlanState","required":true},
                    {"rule":"copy_input_value","field":"response_level","input":"level"}
                ]'::jsonb
                ELSE jsonb_build_array(a.effect)
            END) WITH ORDINALITY AS b(piece, sub)
    ),
    updater = 'flyway-v330',
    update_time = CURRENT_TIMESTAMP
WHERE o.deleted = FALSE
  AND jsonb_typeof(o.effects) = 'array'
  AND (o.effects::text LIKE '%append_event_timeline%'
       OR o.effects::text LIKE '%copy_command_org_from_plan%');
