-- 管廊九份专项预案：分级标准按运营维护手册 10.5.2 写入启动规则。
-- 这些预案的响应步骤只有「应急响应」一档，不另造 I 级、II 级。
-- 只写这一档的分级标准。启动机构、启动和报告要求保持原样。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t123
SET custom_fields = jsonb_set(
        custom_fields,
        '{start_rules}',
        (
            SELECT jsonb_agg(
                CASE
                    WHEN r->>'level' = 'response' THEN jsonb_set(
                        r,
                        '{criteria}',
                        $crit$[
                          "一般突发事故：综合管廊内一种专业管线一般损坏，可通过阀门关闭等措施消除危害的情况，按照启动损坏管线对应的专项应急预案处置。",
                          "严重突发事故：综合管廊内一种或者多种专业管线严重损坏，按照损坏管线对应的专项应急预案需启动相应预案的情况。",
                          "严重突发事故：因地震、塌方等原因造成综合管廊断裂、结构严重损坏，或者因暴雨、洪水、火灾、触电等原因造成综合管廊内人员伤亡的情况。",
                          "其他需要启动应急预案的情况。"
                        ]$crit$::jsonb,
                        true)
                    ELSE r
                END
                ORDER BY ord)
            FROM jsonb_array_elements(custom_fields->'start_rules') WITH ORDINALITY AS t(r, ord)
        ),
        true),
    updater = 'V351',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND jsonb_typeof(custom_fields->'start_rules') = 'array'
  AND name IN (
      '触电事故应急预案',
      '地震塌方应急预案',
      '交通事故应急预案',
      '有限空间中毒窒息应急预案',
      '防汛防暴雨应急预案',
      '爆管应急预案',
      '防恐应急预案',
      '防盗应急预案',
      '火灾事故应急预案'
  );
