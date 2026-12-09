-- 信息上报仍走已有的「上报信息」。脉络这一条带上表种、时机和已经写明的收件方。
-- 不新增动作，不改步骤上报表。V448 不改。

SET search_path TO dynamicbusiness;

UPDATE dynamic_operation
SET extra_inputs = coalesce(extra_inputs, '[]'::jsonb) || '[{"code":"description","name":"这次上报","required":false}]'::jsonb,
    updater = 'V449',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND operation_code = 'submit_report'
  AND (extra_inputs IS NULL OR NOT extra_inputs::text LIKE '%"code":"description"%');

UPDATE dynamic_operation
SET effects = (
        SELECT jsonb_agg(
            CASE
                WHEN effect ->> 'rule' = 'append_list_item'
                 AND effect ->> 'field' = 'event_timeline'
                 AND effect ->> 'kind' = 'submit_report'
                 AND NOT (effect -> 'fields' ? 'description')
                THEN jsonb_set(effect, '{fields}', (effect -> 'fields') || '["description"]'::jsonb)
                ELSE effect
            END
        )
        FROM jsonb_array_elements(effects) effect
    ),
    updater = 'V449',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND operation_code = 'submit_report';

-- 网络预案的名称是「网络及」，上一版匹配「网络与」没有写上。公共文化的表名是「文化场所」，上一版没有对上。
UPDATE ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
      coalesce(plan.custom_fields, '{}'::jsonb),
      '{information_reports}',
      (
        SELECT jsonb_agg(jsonb_build_object(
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
          ) ORDER BY row.ord)
        FROM (
          VALUES
            ('warning', 'warning', '进入预警时发出预警信息通知', '[]'::jsonb, '', '', 1),
            ('initial', 'initial', '立即电话集团公司生产经营与应急值班室后，1小时内书面报告', '["集团公司生产经营与应急值班室"]'::jsonb, '网络', '初报', 2),
            ('followup', 'followup', '初报后4小时内，每日7:00、17:00', '[]'::jsonb, '网络', '续报', 3)
        ) AS row(code, sheet, when_text, recipients, form_keyword, form_kind, ord)
      ),
      true),
    updater = 'V449',
    update_time = CURRENT_TIMESTAMP
WHERE plan.deleted = false
  AND plan.name LIKE '%网络及信息系统%'
  AND NOT (coalesce(plan.custom_fields, '{}'::jsonb) ? 'information_reports');

UPDATE ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
      plan.custom_fields,
      '{information_reports}',
      (
        SELECT jsonb_agg(
          CASE
            WHEN item ->> 'formName' = '' AND item ->> 'sheet' IN ('initial', 'followup') THEN
              item || jsonb_build_object('formName', coalesce((
                SELECT form.name
                FROM public.bpm_form AS form
                WHERE form.deleted = false
                  AND form.name LIKE '%文化场所%'
                  AND form.name LIKE '%' || CASE item ->> 'sheet' WHEN 'initial' THEN '初报' ELSE '续报' END || '%'
                ORDER BY form.id
                LIMIT 1
              ), ''))
            ELSE item
          END
        )
        FROM jsonb_array_elements(plan.custom_fields -> 'information_reports') item
      )),
    updater = 'V449',
    update_time = CURRENT_TIMESTAMP
WHERE plan.deleted = false
  AND plan.name LIKE '%公共文化%'
  AND plan.custom_fields -> 'information_reports' IS NOT NULL;
