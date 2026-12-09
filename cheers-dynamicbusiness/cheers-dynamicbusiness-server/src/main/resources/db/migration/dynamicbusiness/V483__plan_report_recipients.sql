-- 按各预案步骤里写明的报告对象，补上初报和续报的发送对象。
-- 续报仍是预案上的一行安排。每一次填写记在事件上，不在这里拆成多行。
-- 不改时限，不改用哪张表。

SET search_path TO dynamicbusiness;

CREATE FUNCTION v483_set_sheet_recipients(reports jsonb, target_sheet text, names jsonb)
RETURNS jsonb
LANGUAGE sql
AS $$
    SELECT coalesce(jsonb_agg(
        CASE
            WHEN item ->> 'sheet' = target_sheet THEN jsonb_set(item, '{recipients}', names)
            ELSE item
        END
        ORDER BY ord
    ), '[]'::jsonb)
    FROM jsonb_array_elements(reports) WITH ORDINALITY AS src(item, ord)
$$;

-- 网络：书面报告给集团公司生产经营与应急值班室，事发单位同时报告公司领导小组办公室。续报沿同一批对象。
UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
            '["集团公司生产经营与应急值班室","公司领导小组办公室"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '网络及信息系统安全突发事件专项应急预案'
  AND custom_fields ? 'information_reports';

UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(custom_fields -> 'information_reports', 'followup',
            '["集团公司生产经营与应急值班室","公司领导小组办公室"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '网络及信息系统安全突发事件专项应急预案'
  AND custom_fields ? 'information_reports';

-- 公共卫生：公司应急值班室、集团公司应急值班室、当地卫生健康主管部门。续报同一批。
UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司应急值班室","当地卫生健康主管部门"]'::jsonb),
            'followup',
            '["公司应急值班室","集团公司应急值班室","当地卫生健康主管部门"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '公共卫生突发事件专项应急预案'
  AND custom_fields ? 'information_reports';

-- 车辆交通：公司应急值班室书面报告，并报送集团公司、地方政府。
UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司","地方政府"]'::jsonb),
            'followup',
            '["公司应急值班室","集团公司","地方政府"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '车辆交通突发事件专项应急预案'
  AND custom_fields ? 'information_reports';

-- 公共文化：初报给公司应急值班室和地方政府。续报给牵头部门，并继续报公司应急值班室、领导小组办公室和地方政府。
UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","地方政府"]'::jsonb),
            'followup',
            '["牵头部门","公司应急值班室","领导小组办公室","地方政府"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '公共文化场所及文化活动突发事件专项应急预案'
  AND custom_fields ? 'information_reports';

-- 生产安全 4.2：公司应急值班室、集团公司应急值班室、当地安全生产监督部门。续报同一批。
UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门"]'::jsonb),
            'followup',
            '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '生产安全事故综合应急预案'
  AND custom_fields ? 'information_reports';

-- 自然灾害：公司应急值班室、集团公司应急值班室、当地政府、当地安全生产监督部门。续报给牵头部门和集团公司应急值班室。
UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司应急值班室","当地政府","当地安全生产监督部门"]'::jsonb),
            'followup',
            '["牵头部门","集团公司应急值班室"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '自然灾害突发事件专项应急预案'
  AND custom_fields ? 'information_reports';

-- 群体性：10分钟报公司应急值班室，并报集团公司应急值班室、归口管理部门和地方相关部门。续报回报值班室和地方相关部门。
UPDATE ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司应急值班室","归口管理部门","地方相关部门"]'::jsonb),
            'followup',
            '["公司应急值班室","地方相关部门"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '群体性突发事件专项应急预案'
  AND custom_fields ? 'information_reports';

-- 管廊专项写明信息上报同《生产安全事故综合应急预案》4.2。先用这三家。
UPDATE ent_emergentcy_plan_t123
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门"]'::jsonb),
            'followup',
            '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND name IN (
      '触电事故应急预案',
      '交通事故应急预案',
      '有限空间中毒窒息应急预案',
      '防汛防暴雨应急预案',
      '爆管应急预案',
      '火灾事故应急预案'
  )
  AND custom_fields ? 'information_reports';

-- 防恐、地震塌方：4.2 之外还要报上级应急管理机构、公安部门和政府主管部门。
UPDATE ent_emergentcy_plan_t123
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门","上级应急管理机构","公安部门","政府主管部门"]'::jsonb),
            'followup',
            '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门","上级应急管理机构","公安部门","政府主管部门"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND name IN ('防恐应急预案', '地震塌方应急预案')
  AND custom_fields ? 'information_reports';

-- 防盗：4.2 之外还要报上级应急管理机构和公安部门。原文没有政府主管部门。
UPDATE ent_emergentcy_plan_t123
SET custom_fields = jsonb_set(custom_fields, '{information_reports}',
        v483_set_sheet_recipients(
            v483_set_sheet_recipients(custom_fields -> 'information_reports', 'initial',
                '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门","上级应急管理机构","公安部门"]'::jsonb),
            'followup',
            '["公司应急值班室","集团公司应急值班室","当地安全生产监督部门","上级应急管理机构","公安部门"]'::jsonb)),
    updater = 'V483', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND name = '防盗应急预案'
  AND custom_fields ? 'information_reports';

DROP FUNCTION v483_set_sheet_recipients(jsonb, text, jsonb);
