-- 补上潜在突发事件预警信息通知单。
-- 每份预案的信息上报安排写在预案上：什么时候发、发给谁、用哪张表。
-- 初报、续报按表单名称对上已经建好的表。对不上时这一行的表单名称留空，打开时拒绝，不另指定一张。
SET search_path TO dynamicbusiness;

INSERT INTO public.bpm_form (name, status, conf, fields, remark, creator, updater, deleted)
SELECT '潜在突发事件预警信息通知单', 0, $v448conf$
{"form":{"labelPosition":"left","size":"default","labelWidth":"120px","hideRequiredAsterisk":false,"showMessage":true,"inlineMessage":false},"submitBtn":{"show":false,"innerText":"提交"},"resetBtn":{"show":false,"innerText":"重置"}
}$v448conf$, $v448fields$["{\"_fc_id\":\"wn1\",\"type\":\"fcRow\",\"props\":{\"gutter\":0},\"children\":[{\"_fc_id\":\"wn1c\",\"type\":\"col\",\"props\":{\"span\":24},\"children\":[{\"_fc_id\":\"wn1t\",\"type\":\"div\",\"title\":\"潜在突发事件预警信息通知单\",\"props\":{\"sheet\":\"section\"}}]}]}","{\"_fc_id\":\"wn2\",\"type\":\"fcRow\",\"props\":{\"gutter\":0},\"children\":[{\"_fc_id\":\"wn2a\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn2al\",\"type\":\"div\",\"title\":\"预警级别\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn2b\",\"type\":\"col\",\"props\":{\"span\":20},\"children\":[{\"_fc_id\":\"wn2bf\",\"type\":\"input\",\"field\":\"warning_level\",\"title\":\"\",\"props\":{\"placeholder\":\"\"}}]}]}","{\"_fc_id\":\"wn3\",\"type\":\"fcRow\",\"props\":{\"gutter\":0},\"children\":[{\"_fc_id\":\"wn3a\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn3al\",\"type\":\"div\",\"title\":\"预警单位\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn3b\",\"type\":\"col\",\"props\":{\"span\":20},\"children\":[{\"_fc_id\":\"wn3bf\",\"type\":\"input\",\"field\":\"warning_org\",\"title\":\"\",\"props\":{\"placeholder\":\"\"}}]}]}","{\"_fc_id\":\"wn4\",\"type\":\"fcRow\",\"props\":{\"gutter\":0},\"children\":[{\"_fc_id\":\"wn4a\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn4al\",\"type\":\"div\",\"title\":\"预警事由\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn4b\",\"type\":\"col\",\"props\":{\"span\":20},\"children\":[{\"_fc_id\":\"wn4bf\",\"type\":\"input\",\"field\":\"warning_reason\",\"title\":\"\",\"props\":{\"placeholder\":\"\",\"type\":\"textarea\",\"rows\":4}}]}]}","{\"_fc_id\":\"wn5\",\"type\":\"fcRow\",\"props\":{\"gutter\":0},\"children\":[{\"_fc_id\":\"wn5a\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn5al\",\"type\":\"div\",\"title\":\"应急要求\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn5b\",\"type\":\"col\",\"props\":{\"span\":20},\"children\":[{\"_fc_id\":\"wn5bf\",\"type\":\"input\",\"field\":\"emergency_requirement\",\"title\":\"\",\"props\":{\"placeholder\":\"\",\"type\":\"textarea\",\"rows\":4}}]}]}","{\"_fc_id\":\"wn6\",\"type\":\"fcRow\",\"props\":{\"gutter\":0},\"children\":[{\"_fc_id\":\"wn6a\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn6al\",\"type\":\"div\",\"title\":\"备注\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn6b\",\"type\":\"col\",\"props\":{\"span\":20},\"children\":[{\"_fc_id\":\"wn6bf\",\"type\":\"input\",\"field\":\"remark\",\"title\":\"\",\"props\":{\"placeholder\":\"\",\"type\":\"textarea\",\"rows\":4}}]}]}","{\"_fc_id\":\"wn7\",\"type\":\"fcRow\",\"props\":{\"gutter\":0},\"children\":[{\"_fc_id\":\"wn7a\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn7al\",\"type\":\"div\",\"title\":\"填表\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn7b\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn7bf\",\"type\":\"input\",\"field\":\"filler\",\"title\":\"\",\"props\":{\"placeholder\":\"\"}}]},{\"_fc_id\":\"wn7c\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn7cl\",\"type\":\"div\",\"title\":\"审核\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn7d\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn7df\",\"type\":\"input\",\"field\":\"reviewer\",\"title\":\"\",\"props\":{\"placeholder\":\"\"}}]},{\"_fc_id\":\"wn7e\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn7el\",\"type\":\"div\",\"title\":\"时间\",\"props\":{\"sheet\":\"label\"}}]},{\"_fc_id\":\"wn7f\",\"type\":\"col\",\"props\":{\"span\":4},\"children\":[{\"_fc_id\":\"wn7ff\",\"type\":\"input\",\"field\":\"filled_at\",\"title\":\"\",\"props\":{\"placeholder\":\"\"}}]}]}"]
$v448fields$,
       '附件3 突发事件信息报告表。各预案共用这一张预警通知单', 'V448', 'V448', false
WHERE NOT EXISTS (
  SELECT 1 FROM public.bpm_form WHERE deleted = false AND name = '潜在突发事件预警信息通知单'
);

CREATE TEMP TABLE v448_report (
  plan_like text,
  code text,
  sheet text,
  when_text text,
  recipients jsonb,
  form_keyword text,
  form_kind text,
  ord int
) ON COMMIT DROP;

INSERT INTO v448_report (plan_like, code, sheet, when_text, recipients, form_keyword, form_kind, ord) VALUES
  ('%网络与信息系统%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%网络与信息系统%预案', 'initial', 'initial', '立即电话集团公司生产经营与应急值班室后，1小时内书面报告', '["集团公司生产经营与应急值班室"]'::jsonb, '网络', '初报', 2),
  ('%网络与信息系统%预案', 'followup', 'followup', '初报后4小时内，每日7:00、17:00', '[]'::jsonb, '网络', '续报', 3),
  ('%公共卫生%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%公共卫生%预案', 'initial', 'initial', '1小时内书面报告集团公司应急值班室，并在1小时内报告当地卫生健康主管部门', '["集团公司应急值班室", "当地卫生健康主管部门"]'::jsonb, '公共卫生', '初报', 2),
  ('%公共卫生%预案', 'followup', 'followup', '初报后3小时内，每日6:00、16:00', '[]'::jsonb, '公共卫生', '续报', 3),
  ('%车辆交通%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%车辆交通%预案', 'initial', 'initial', '发生后5分钟内电话报告公司应急值班室，30分钟内书面报告', '["公司"]'::jsonb, '车辆交通', '初报', 2),
  ('%车辆交通%预案', 'followup', 'followup', '初报后3小时内，每日6:00、16:00', '[]'::jsonb, '车辆交通', '续报', 3),
  ('%公共文化%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%公共文化%预案', 'initial', 'initial', '5分钟内电话公司应急值班室，30分钟内书面报告，并报告地方政府', '["公司", "地方政府"]'::jsonb, '公共文化', '初报', 2),
  ('%公共文化%预案', 'followup', 'followup', '初报后3小时内向牵头部门报告', '["牵头部门"]'::jsonb, '公共文化', '续报', 3),
  ('%生产安全%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%生产安全%预案', 'initial', 'initial', '达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '生产安全', '初报', 2),
  ('%生产安全%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '生产安全', '续报', 3),
  ('%自然灾害%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%自然灾害%预案', 'initial', 'initial', '1小时内书面报告集团公司应急值班室，并在1小时内报告当地政府', '["集团公司应急值班室", "当地政府"]'::jsonb, '自然灾害', '初报', 2),
  ('%自然灾害%预案', 'followup', 'followup', '初报后3小时内向牵头部门报告，每日6:00、16:00', '["牵头部门"]'::jsonb, '自然灾害', '续报', 3),
  ('%群体性%预案', 'warning', 'warning', '发现可能引发群体性事件的苗头时，外部隐患协调当地党委、政府，并上报公共关系部或办公室', '["当地党委", "当地政府", "公共关系部", "办公室"]'::jsonb, '', '', 1),
  ('%群体性%预案', 'initial', 'initial', '现场和所属单位应急领导小组第一时间书面报送地方相关部门', '["地方相关部门"]'::jsonb, '群体性', '初报', 2),
  ('%群体性%预案', 'followup', 'followup', '情况变化后再次报送地方相关部门', '["地方相关部门"]'::jsonb, '群体性', '续报', 3),
  ('%触电%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%触电%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '触电', '初报', 2),
  ('%触电%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '触电', '续报', 3),
  ('%地震塌方%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%地震塌方%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '地震', '初报', 2),
  ('%地震塌方%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '地震', '续报', 3),
  ('%交通事故%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%交通事故%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '交通事故', '初报', 2),
  ('%交通事故%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '交通事故', '续报', 3),
  ('%有限空间%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%有限空间%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '有限空间', '初报', 2),
  ('%有限空间%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '有限空间', '续报', 3),
  ('%防汛%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%防汛%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '防汛', '初报', 2),
  ('%防汛%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '防汛', '续报', 3),
  ('%爆管%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%爆管%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '爆管', '初报', 2),
  ('%爆管%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '爆管', '续报', 3),
  ('%防恐%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%防恐%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '防恐', '初报', 2),
  ('%防恐%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '防恐', '续报', 3),
  ('%防盗%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%防盗%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '防盗', '初报', 2),
  ('%防盗%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '防盗', '续报', 3),
  ('%火灾%预案', 'warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
  ('%火灾%预案', 'initial', 'initial', '信息上报同《生产安全事故综合应急预案》4.2。达到Ⅲ级及以上，15分钟内电话后1小时内书面报告集团公司应急值班室；事发单位1小时内向当地安全生产监督部门报告', '["集团公司应急值班室", "当地安全生产监督部门"]'::jsonb, '火灾', '初报', 2),
  ('%火灾%预案', 'followup', 'followup', '初报后按情况变化，应急状态下每日7:00、17:00', '[]'::jsonb, '火灾', '续报', 3);

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
      coalesce(plan.custom_fields, '{}'::jsonb),
      '{information_reports}',
      (
        SELECT jsonb_agg(
          jsonb_build_object(
            'code', row.code,
            'sheet', row.sheet,
            'whenText', row.when_text,
            'recipients', row.recipients,
            'formName', CASE
              WHEN row.sheet = 'warning' THEN '潜在突发事件预警信息通知单'
              ELSE coalesce((
                SELECT form.name
                FROM public.bpm_form AS form
                WHERE form.deleted = false
                  AND form.name LIKE '%' || row.form_keyword || '%'
                  AND form.name LIKE '%' || row.form_kind || '%'
                ORDER BY form.id
                LIMIT 1
              ), '')
            END
          )
          ORDER BY row.ord
        )
        FROM v448_report AS row
        WHERE plan.name LIKE row.plan_like
      ),
      true)
WHERE plan.deleted = false
  AND EXISTS (
    SELECT 1 FROM v448_report AS row WHERE plan.name LIKE row.plan_like
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t123 AS plan
SET custom_fields = jsonb_set(
      coalesce(plan.custom_fields, '{}'::jsonb),
      '{information_reports}',
      (
        SELECT jsonb_agg(
          jsonb_build_object(
            'code', row.code,
            'sheet', row.sheet,
            'whenText', row.when_text,
            'recipients', row.recipients,
            'formName', CASE
              WHEN row.sheet = 'warning' THEN '潜在突发事件预警信息通知单'
              ELSE coalesce((
                SELECT form.name
                FROM public.bpm_form AS form
                WHERE form.deleted = false
                  AND form.name LIKE '%' || row.form_keyword || '%'
                  AND form.name LIKE '%' || row.form_kind || '%'
                ORDER BY form.id
                LIMIT 1
              ), '')
            END
          )
          ORDER BY row.ord
        )
        FROM v448_report AS row
        WHERE plan.name LIKE row.plan_like
      ),
      true)
WHERE plan.deleted = false
  AND EXISTS (
    SELECT 1 FROM v448_report AS row WHERE plan.name LIKE row.plan_like
  );
