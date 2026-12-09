-- 自然灾害突发事件专项应急预案：把原文 1.4 的分级标准写入启动规则。
-- 只改每一级的等级名称和分级标准。启动机构、启动和报告要求保持原样。
-- 不写入附件 1 的国家灾害等级定义。不改其他预案。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        custom_fields,
        '{start_rules}',
        (
            SELECT jsonb_agg(
                CASE r->>'level'
                    WHEN 'I' THEN jsonb_set(
                        jsonb_set(r, '{name}', to_jsonb('Ⅰ级（集团公司级）'::text), true),
                        '{criteria}',
                        $i$[
                          "公司或项目所在地发生地震烈度Ⅶ（7）度及以上地震。",
                          "项目所在地某个流域发生特大洪水，或多个流域同时发生大洪水，或大江大河干流重要河段堤防决口，或重点大型水库垮坝，造成或可能造成油气储运设施损毁。",
                          "因自然灾害造成或可能造成紧急转移安置公司员工（含家属）100人及以上。",
                          "因自然灾害及其次生灾害造成的人员伤亡、直接经济损失、环境污染或社会影响，达到公司《突发事件总体应急预案》的Ⅰ级标准。"
                        ]$i$::jsonb,
                        true)
                    WHEN 'II' THEN jsonb_set(
                        jsonb_set(r, '{name}', to_jsonb('Ⅱ级（公司级）'::text), true),
                        '{criteria}',
                        $ii$[
                          "公司或项目所在地发生地震烈度Ⅵ（6）度以上、Ⅶ（7）度以下地震。",
                          "项目所在地一个流域发生大洪水，或大江大河干流一般河段及主要支流堤防决口，或多地发生严重洪涝，造成或可能造成油气储运设施损坏。",
                          "因自然灾害造成或可能造成紧急转移安置员工（含家属）50人以上、100人以下。",
                          "伤亡、损失、污染或社会影响达到公司总体预案的Ⅱ级标准。"
                        ]$ii$::jsonb,
                        true)
                    WHEN 'III' THEN jsonb_set(
                        jsonb_set(r, '{name}', to_jsonb('Ⅲ级（所属单位级）'::text), true),
                        '{criteria}',
                        $iii$[
                          "公司或项目所在地发生地震烈度Ⅴ（5）度以上、Ⅵ（6）度以下地震。",
                          "项目所在地大江大河干流堤防出现重大险情，或大中型水库出现严重险情，或小型水库垮坝，影响工程建设项目正常施工。",
                          "因自然灾害造成或可能造成紧急转移安置员工（含家属）20人以上、50人以下。",
                          "伤亡、损失、污染或社会影响达到公司总体预案的Ⅲ级标准。"
                        ]$iii$::jsonb,
                        true)
                    WHEN 'IV' THEN jsonb_set(
                        jsonb_set(r, '{name}', to_jsonb('Ⅳ级（施工现场级）'::text), true),
                        '{criteria}',
                        $iv$[
                          "低于Ⅲ级自然灾害突发事件指标的，为Ⅳ级。"
                        ]$iv$::jsonb,
                        true)
                    ELSE r
                END
                ORDER BY ord)
            FROM jsonb_array_elements(custom_fields->'start_rules') WITH ORDINALITY AS t(r, ord)
        ),
        true),
    updater = 'V350',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND name = '自然灾害突发事件专项应急预案'
  AND jsonb_typeof(custom_fields->'start_rules') = 'array';
