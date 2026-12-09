-- 网络、公共文化、生产安全、自然灾害、群体性各自按自己的信息接报章节写入信息报送图。
-- 不套公共卫生、车辆的质量安全环保部路径。不改 id 11、12。
-- 0316-5975952 对不上已有通讯录，值班室不预选。010-87981234 对得上集团公司应急值班室，只在写了这个号码的预案上预选。
-- 第一时间、立即、及时不写分钟。越级和亡人、火灾爆炸只记在图上，不按事件起算。
-- 不符合的线不写上报。

-- 网络及信息系统安全。第 3 章：公司Ⅴ级及以上报领导小组办公室。
-- 办公室评估到集团公司Ⅲ级及以上，再报集团生产经营与应急值班室、所属企业应急领导小组，
-- 并同时报公司应急领导小组、网络安全运营中心和地方政府。书面是 1 小时。
-- 续报：事发单位初报后 3 小时报办公室；Ⅲ级及以上领导小组初报后 4 小时报运营中心，每日 7:00、17:00。
-- 终报：处置结束后 5 天内报办公室；Ⅲ级及以上经领导小组审批后同时报运营中心。
-- 四种敏感情形可以越级，章节没有分钟，报到集团公司生产经营与应急值班室。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        COALESCE(plan.custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        $flow10$
{
  "nodes": [
    {"id": "scene", "label": "事发单位", "contactId": null, "kind": "step"},
    {"id": "judge-v", "label": "公司Ⅴ级及以上", "contactId": null, "kind": "decision"},
    {"id": "end-v", "label": "不向领导小组办公室报告", "contactId": null, "kind": "end"},
    {"id": "office", "label": "网络与信息系统安全突发事件应急领导小组办公室", "contactId": null, "kind": "step"},
    {"id": "judge-iii", "label": "集团公司Ⅲ级及以上", "contactId": null, "kind": "decision"},
    {"id": "end-iii", "label": "不向集团报告", "contactId": null, "kind": "end"},
    {"id": "groupDuty", "label": "集团公司生产经营与应急值班室", "contactId": null, "kind": "step"},
    {"id": "company", "label": "公司应急领导小组", "contactId": null, "kind": "step"},
    {"id": "enterprise", "label": "所属企业应急领导小组", "contactId": null, "kind": "step"},
    {"id": "special", "label": "网络与信息系统安全突发事件应急领导小组", "contactId": null, "kind": "step"},
    {"id": "soc", "label": "网络安全运营中心", "contactId": null, "kind": "step"},
    {"id": "local", "label": "地方政府有关部门", "contactId": null, "kind": "step"},
    {"id": "judge-411", "label": "敏感时期等情形", "contactId": null, "kind": "decision"},
    {"id": "end-411", "label": "不符合", "contactId": null, "kind": "end"}
  ],
  "edges": [
    {"id": "scene-judge-v", "source": "scene", "target": "judge-v", "side": "down", "label": "", "reports": []},
    {"id": "judge-v-office", "source": "judge-v", "target": "office", "side": "down", "label": "第一时间", "reports": [
      {"id": "follow-3h", "kind": "followup", "whenLevel": "", "limit": {"type": "minutes", "minutes": 180, "from": "initial_report"}},
      {"id": "final-5d", "kind": "final", "whenLevel": "", "limit": {"type": "when_closed"}}
    ]},
    {"id": "judge-v-no", "source": "judge-v", "target": "end-v", "side": "left", "label": "不符合", "reports": []},
    {"id": "office-judge-iii", "source": "office", "target": "judge-iii", "side": "down", "label": "", "reports": []},
    {"id": "judge-iii-group", "source": "judge-iii", "target": "groupDuty", "side": "down", "label": "1小时书面", "reports": [
      {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
    ]},
    {"id": "judge-iii-company", "source": "judge-iii", "target": "company", "side": "down", "label": "电话报告", "reports": []},
    {"id": "judge-iii-enterprise", "source": "judge-iii", "target": "enterprise", "side": "down", "label": "立即报告", "reports": []},
    {"id": "judge-iii-special", "source": "judge-iii", "target": "special", "side": "down", "label": "", "reports": []},
    {"id": "judge-iii-local", "source": "judge-iii", "target": "local", "side": "down", "label": "同时报告", "reports": []},
    {"id": "judge-iii-no", "source": "judge-iii", "target": "end-iii", "side": "left", "label": "不符合", "reports": []},
    {"id": "special-soc", "source": "special", "target": "soc", "side": "down", "label": "续报", "reports": [
      {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
      {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}},
      {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
    ]},
    {"id": "scene-judge-411", "source": "scene", "target": "judge-411", "side": "left", "label": "", "reports": []},
    {"id": "scene-group-skip", "source": "judge-411", "target": "groupDuty", "side": "down", "label": "越级报送", "reports": [
      {"id": "skip", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "when_closed"}}
    ]},
    {"id": "judge-411-no", "source": "judge-411", "target": "end-411", "side": "left", "label": "不符合", "reports": []}
  ]
}
$flow10$::jsonb,
        true)
WHERE plan.id = 10
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NULL;

-- 公共文化。4.2：Ⅲ级及以上才报公司应急值班室。5 分钟电话，30 分钟书面，同时报地方政府。
-- 续报初报后 3 小时向牵头部门，每日 6:00、16:00。终报处置结束后及时报告。
-- 值班室再通报应急领导小组办公室，办公室立即向突发事件应急领导小组报告。
-- 所属单位同时按规定时间报办公室和纪委办公室。四种敏感情形可以越级报到值班室，没有分钟。
-- 图 4-1 是应急响应流程，不拿来当信息报送图。本章没有向集团报告。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        COALESCE(plan.custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        $flow13$
{
  "nodes": [
    {"id": "scene", "label": "所属单位", "contactId": null, "kind": "step"},
    {"id": "judge-iii", "label": "Ⅲ级及以上", "contactId": null, "kind": "decision"},
    {"id": "end-iii", "label": "不向公司应急值班室报告", "contactId": null, "kind": "end"},
    {"id": "duty", "label": "公司应急值班室", "contactId": null, "kind": "step"},
    {"id": "local", "label": "地方政府有关部门", "contactId": null, "kind": "step"},
    {"id": "office", "label": "公共文化场所和文化活动突发事件应急领导小组办公室", "contactId": null, "kind": "step"},
    {"id": "discipline", "label": "公司纪委办公室（综合监督部）", "contactId": null, "kind": "step"},
    {"id": "lead", "label": "牵头部门", "contactId": null, "kind": "step"},
    {"id": "leadership", "label": "公共文化场所和文化活动突发事件应急领导小组", "contactId": null, "kind": "step"},
    {"id": "judge-411", "label": "敏感时期等情形", "contactId": null, "kind": "decision"},
    {"id": "end-411", "label": "不符合", "contactId": null, "kind": "end"}
  ],
  "edges": [
    {"id": "scene-judge-iii", "source": "scene", "target": "judge-iii", "side": "down", "label": "", "reports": []},
    {"id": "judge-iii-duty", "source": "judge-iii", "target": "duty", "side": "down", "label": "5分钟", "reports": [
      {"id": "phone", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}},
      {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 30, "from": "intake"}},
      {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
    ]},
    {"id": "judge-iii-local", "source": "judge-iii", "target": "local", "side": "down", "label": "同时报告", "reports": []},
    {"id": "judge-iii-office", "source": "judge-iii", "target": "office", "side": "down", "label": "", "reports": []},
    {"id": "judge-iii-discipline", "source": "judge-iii", "target": "discipline", "side": "down", "label": "", "reports": []},
    {"id": "judge-iii-lead", "source": "judge-iii", "target": "lead", "side": "down", "label": "续报", "reports": [
      {"id": "follow-3h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 180, "from": "initial_report"}},
      {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["06:00", "16:00"]}}
    ]},
    {"id": "judge-iii-no", "source": "judge-iii", "target": "end-iii", "side": "left", "label": "不符合", "reports": []},
    {"id": "duty-office", "source": "duty", "target": "office", "side": "down", "label": "通报", "reports": []},
    {"id": "office-leadership", "source": "office", "target": "leadership", "side": "down", "label": "立即报告", "reports": []},
    {"id": "scene-judge-411", "source": "scene", "target": "judge-411", "side": "left", "label": "", "reports": []},
    {"id": "scene-duty-skip", "source": "judge-411", "target": "duty", "side": "down", "label": "越级报送", "reports": [
      {"id": "skip", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "when_closed"}}
    ]},
    {"id": "judge-411-no", "source": "judge-411", "target": "end-411", "side": "left", "label": "不符合", "reports": []}
  ]
}
$flow13$::jsonb,
        true)
WHERE plan.id = 13
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NULL;

-- 生产安全。3.1：Ⅲ级及以上报公司应急值班室，5 分钟电话，30 分钟书面，同时报地方政府。
-- 续报初报后 3 小时由所属单位应急领导小组向牵头部门（管道工程部、LNG 工程部），每日 6:00、16:00。
-- 值班室同时报公司应急领导小组办公室和牵头部门。办公室再向公司应急领导小组各成员报告，这一条不看等级。
-- 牵头部门并排呈报专项应急领导小组、纪委办公室、机关其他相关部门。
-- Ⅲ级再及时上报专项应急领导小组办公室。Ⅱ级再立即上报公司应急领导小组组长和副组长。
-- 向集团只在Ⅲ级及以上：15 分钟电话或接到报送后 10 分钟，1 小时书面，报到集团公司应急值班室。
-- 续报初报后 4 小时到集团公司工程部，每日 7:00、17:00。
-- 图上亡人、火灾爆炸是加报，15 分钟内同时报到集团公司应急值班室，不另画不符合。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        COALESCE(plan.custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        $flow14$
{
  "nodes": [
    {"id": "scene", "label": "所属单位", "contactId": null, "kind": "step"},
    {"id": "judge-unit", "label": "Ⅲ级及以上", "contactId": null, "kind": "decision"},
    {"id": "end-unit", "label": "不向公司应急值班室报告", "contactId": null, "kind": "end"},
    {"id": "duty", "label": "公司应急值班室", "contactId": null, "kind": "step"},
    {"id": "local", "label": "地方政府有关部门", "contactId": null, "kind": "step"},
    {"id": "lead", "label": "牵头部门（管道工程部、LNG工程部）", "contactId": null, "kind": "step"},
    {"id": "office", "label": "公司应急领导小组办公室", "contactId": null, "kind": "step"},
    {"id": "company", "label": "公司应急领导小组", "contactId": null, "kind": "step"},
    {"id": "special", "label": "生产安全专项应急领导小组", "contactId": null, "kind": "step"},
    {"id": "discipline", "label": "公司纪委办公室（综合监督部）", "contactId": null, "kind": "step"},
    {"id": "organs", "label": "机关其他相关部门", "contactId": null, "kind": "step"},
    {"id": "judge-iii", "label": "Ⅲ级", "contactId": null, "kind": "decision"},
    {"id": "end-iii", "label": "不符合", "contactId": null, "kind": "end"},
    {"id": "specialOffice", "label": "公司生产安全专项应急领导小组办公室", "contactId": null, "kind": "step"},
    {"id": "judge-ii", "label": "Ⅱ级", "contactId": null, "kind": "decision"},
    {"id": "end-ii", "label": "不符合", "contactId": null, "kind": "end"},
    {"id": "judge-group", "label": "Ⅲ级及以上", "contactId": null, "kind": "decision"},
    {"id": "end-group", "label": "不向集团报告", "contactId": null, "kind": "end"},
    {"id": "groupDuty", "label": "集团公司应急值班室", "contactId": 92, "kind": "step"},
    {"id": "groupEng", "label": "集团公司工程部", "contactId": null, "kind": "step"},
    {"id": "judge-fatal", "label": "亡人、火灾爆炸", "contactId": null, "kind": "decision"}
  ],
  "edges": [
    {"id": "scene-judge-unit", "source": "scene", "target": "judge-unit", "side": "down", "label": "", "reports": []},
    {"id": "judge-unit-duty", "source": "judge-unit", "target": "duty", "side": "down", "label": "5分钟", "reports": [
      {"id": "phone", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}},
      {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 30, "from": "intake"}},
      {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
    ]},
    {"id": "judge-unit-local", "source": "judge-unit", "target": "local", "side": "down", "label": "同时报告", "reports": []},
    {"id": "judge-unit-lead", "source": "judge-unit", "target": "lead", "side": "down", "label": "续报", "reports": [
      {"id": "follow-3h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 180, "from": "initial_report"}},
      {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["06:00", "16:00"]}}
    ]},
    {"id": "judge-unit-no", "source": "judge-unit", "target": "end-unit", "side": "left", "label": "不符合", "reports": []},
    {"id": "duty-office", "source": "duty", "target": "office", "side": "down", "label": "立即报告", "reports": []},
    {"id": "duty-lead", "source": "duty", "target": "lead", "side": "down", "label": "通报", "reports": []},
    {"id": "office-company", "source": "office", "target": "company", "side": "down", "label": "立即报告", "reports": []},
    {"id": "lead-special", "source": "lead", "target": "special", "side": "down", "label": "", "reports": []},
    {"id": "lead-discipline", "source": "lead", "target": "discipline", "side": "down", "label": "", "reports": []},
    {"id": "lead-organs", "source": "lead", "target": "organs", "side": "down", "label": "", "reports": []},
    {"id": "lead-judge-iii", "source": "lead", "target": "judge-iii", "side": "right", "label": "", "reports": []},
    {"id": "judge-iii-office", "source": "judge-iii", "target": "specialOffice", "side": "down", "label": "及时上报", "reports": []},
    {"id": "judge-iii-no", "source": "judge-iii", "target": "end-iii", "side": "right", "label": "不符合", "reports": []},
    {"id": "lead-judge-ii", "source": "lead", "target": "judge-ii", "side": "right", "label": "", "reports": []},
    {"id": "judge-ii-company", "source": "judge-ii", "target": "company", "side": "down", "label": "立即上报", "reports": []},
    {"id": "judge-ii-no", "source": "judge-ii", "target": "end-ii", "side": "right", "label": "不符合", "reports": []},
    {"id": "company-judge-group", "source": "company", "target": "judge-group", "side": "down", "label": "", "reports": []},
    {"id": "company-group-duty", "source": "judge-group", "target": "groupDuty", "side": "down", "label": "初报", "reports": [
      {"id": "phone-15", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 15, "from": "intake"}},
      {"id": "phone-10", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "received_report"}},
      {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}},
      {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
    ]},
    {"id": "company-group-eng", "source": "judge-group", "target": "groupEng", "side": "down", "label": "续报", "reports": [
      {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
      {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}}
    ]},
    {"id": "judge-group-no", "source": "judge-group", "target": "end-group", "side": "left", "label": "不符合", "reports": []},
    {"id": "duty-judge-fatal", "source": "duty", "target": "judge-fatal", "side": "left", "label": "", "reports": []},
    {"id": "scene-company-fatal", "source": "judge-fatal", "target": "groupDuty", "side": "down", "label": "15分钟内同时上报", "reports": [
      {"id": "fatal", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "minutes", "minutes": 15, "from": "intake"}}
    ]}
  ]
}
$flow14$::jsonb,
        true)
WHERE plan.id = 14
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NULL;

-- 自然灾害。接报和呈报与生产安全同一套，专项名称换成自然灾害。
-- 向集团的初报仍是 15 分钟或接到报送后 10 分钟，加 1 小时书面，对象是集团公司应急值班室。
-- 续报初报后 4 小时报到集团公司生产部和工程部，并抄报集团公司应急值班室。每日 7:00、17:00。
-- 亡人、火灾爆炸仍是图上的加报，15 分钟，不另画不符合。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        COALESCE(plan.custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        $flow15$
{
  "nodes": [
    {"id": "scene", "label": "所属单位", "contactId": null, "kind": "step"},
    {"id": "judge-unit", "label": "Ⅲ级及以上", "contactId": null, "kind": "decision"},
    {"id": "end-unit", "label": "不向公司应急值班室报告", "contactId": null, "kind": "end"},
    {"id": "duty", "label": "公司应急值班室", "contactId": null, "kind": "step"},
    {"id": "local", "label": "地方政府有关部门", "contactId": null, "kind": "step"},
    {"id": "lead", "label": "牵头部门（管道工程部、LNG工程部）", "contactId": null, "kind": "step"},
    {"id": "office", "label": "公司应急领导小组办公室", "contactId": null, "kind": "step"},
    {"id": "company", "label": "公司应急领导小组", "contactId": null, "kind": "step"},
    {"id": "special", "label": "自然灾害突发事件专项应急领导小组", "contactId": null, "kind": "step"},
    {"id": "discipline", "label": "公司纪委办公室（综合监督部）", "contactId": null, "kind": "step"},
    {"id": "organs", "label": "机关其他相关部门", "contactId": null, "kind": "step"},
    {"id": "judge-iii", "label": "Ⅲ级", "contactId": null, "kind": "decision"},
    {"id": "end-iii", "label": "不符合", "contactId": null, "kind": "end"},
    {"id": "specialOffice", "label": "公司自然灾害突发事件专项应急领导小组办公室", "contactId": null, "kind": "step"},
    {"id": "judge-ii", "label": "Ⅱ级", "contactId": null, "kind": "decision"},
    {"id": "end-ii", "label": "不符合", "contactId": null, "kind": "end"},
    {"id": "judge-group", "label": "Ⅲ级及以上", "contactId": null, "kind": "decision"},
    {"id": "end-group", "label": "不向集团报告", "contactId": null, "kind": "end"},
    {"id": "groupDuty", "label": "集团公司应急值班室", "contactId": 92, "kind": "step"},
    {"id": "groupProd", "label": "集团公司生产部", "contactId": null, "kind": "step"},
    {"id": "groupEng", "label": "集团公司工程部", "contactId": null, "kind": "step"},
    {"id": "judge-fatal", "label": "亡人、火灾爆炸", "contactId": null, "kind": "decision"}
  ],
  "edges": [
    {"id": "scene-judge-unit", "source": "scene", "target": "judge-unit", "side": "down", "label": "", "reports": []},
    {"id": "judge-unit-duty", "source": "judge-unit", "target": "duty", "side": "down", "label": "5分钟", "reports": [
      {"id": "phone", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}},
      {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 30, "from": "intake"}},
      {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
    ]},
    {"id": "judge-unit-local", "source": "judge-unit", "target": "local", "side": "down", "label": "同时报告", "reports": []},
    {"id": "judge-unit-lead", "source": "judge-unit", "target": "lead", "side": "down", "label": "续报", "reports": [
      {"id": "follow-3h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 180, "from": "initial_report"}},
      {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["06:00", "16:00"]}}
    ]},
    {"id": "judge-unit-no", "source": "judge-unit", "target": "end-unit", "side": "left", "label": "不符合", "reports": []},
    {"id": "duty-office", "source": "duty", "target": "office", "side": "down", "label": "立即报告", "reports": []},
    {"id": "duty-lead", "source": "duty", "target": "lead", "side": "down", "label": "通报", "reports": []},
    {"id": "office-company", "source": "office", "target": "company", "side": "down", "label": "立即报告", "reports": []},
    {"id": "lead-special", "source": "lead", "target": "special", "side": "down", "label": "", "reports": []},
    {"id": "lead-discipline", "source": "lead", "target": "discipline", "side": "down", "label": "", "reports": []},
    {"id": "lead-organs", "source": "lead", "target": "organs", "side": "down", "label": "", "reports": []},
    {"id": "lead-judge-iii", "source": "lead", "target": "judge-iii", "side": "right", "label": "", "reports": []},
    {"id": "judge-iii-office", "source": "judge-iii", "target": "specialOffice", "side": "down", "label": "及时上报", "reports": []},
    {"id": "judge-iii-no", "source": "judge-iii", "target": "end-iii", "side": "right", "label": "不符合", "reports": []},
    {"id": "lead-judge-ii", "source": "lead", "target": "judge-ii", "side": "right", "label": "", "reports": []},
    {"id": "judge-ii-company", "source": "judge-ii", "target": "company", "side": "down", "label": "立即上报", "reports": []},
    {"id": "judge-ii-no", "source": "judge-ii", "target": "end-ii", "side": "right", "label": "不符合", "reports": []},
    {"id": "company-judge-group", "source": "company", "target": "judge-group", "side": "down", "label": "", "reports": []},
    {"id": "company-group-duty", "source": "judge-group", "target": "groupDuty", "side": "down", "label": "初报", "reports": [
      {"id": "phone-15", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 15, "from": "intake"}},
      {"id": "phone-10", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "received_report"}},
      {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}},
      {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}},
      {"id": "copy-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
      {"id": "copy-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}}
    ]},
    {"id": "company-group-prod", "source": "judge-group", "target": "groupProd", "side": "down", "label": "续报", "reports": [
      {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
      {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}}
    ]},
    {"id": "company-group-eng", "source": "judge-group", "target": "groupEng", "side": "down", "label": "续报", "reports": [
      {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
      {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}}
    ]},
    {"id": "judge-group-no", "source": "judge-group", "target": "end-group", "side": "left", "label": "不符合", "reports": []},
    {"id": "duty-judge-fatal", "source": "duty", "target": "judge-fatal", "side": "left", "label": "", "reports": []},
    {"id": "scene-company-fatal", "source": "judge-fatal", "target": "groupDuty", "side": "down", "label": "15分钟内同时上报", "reports": [
      {"id": "fatal", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "minutes", "minutes": 15, "from": "intake"}}
    ]}
  ]
}
$flow15$::jsonb,
        true)
WHERE plan.id = 15
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NULL;

-- 群体性。现场 5 分钟到所属单位应急领导小组。事发单位到公司应急值班室不得超过 10 分钟。
-- 外部事件第一时间报地方相关部门。
-- Ⅱ级及以上，值班室立即向公司应急领导小组汇报，再报集团公司应急值班室和归口管理部门。图上这一跳是 10 分钟。
-- 较大时，值班室并排汇报公司应急办公室、内部员工应急办公室、外部群体性应急办公室，再汇到群体性突发事件应急领导小组，然后报公司应急领导小组。
-- 一般只报到值班室，处置结果再报值班室。
-- 亡人、火灾爆炸是加报，5 分钟内报到公司应急领导小组，不另画不符合。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        COALESCE(plan.custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        $flow16$
{
  "nodes": [
    {"id": "scene", "label": "突发事件现场", "contactId": null, "kind": "step"},
    {"id": "unit", "label": "所属单位应急领导小组", "contactId": null, "kind": "step"},
    {"id": "local", "label": "外部事件报地方相关部门", "contactId": null, "kind": "step"},
    {"id": "duty", "label": "公司应急值班室", "contactId": null, "kind": "step"},
    {"id": "judge-ii", "label": "Ⅱ级及以上", "contactId": null, "kind": "decision"},
    {"id": "company", "label": "公司应急领导小组", "contactId": null, "kind": "step"},
    {"id": "groupDuty", "label": "集团公司应急值班室", "contactId": null, "kind": "step"},
    {"id": "groupDept", "label": "集团公司归口管理部门", "contactId": null, "kind": "step"},
    {"id": "judge-larger", "label": "较大", "contactId": null, "kind": "decision"},
    {"id": "end-larger", "label": "不向应急办公室汇报", "contactId": null, "kind": "end"},
    {"id": "companyOffice", "label": "公司应急办公室", "contactId": null, "kind": "step"},
    {"id": "inner", "label": "内部员工群体性突发事件应急领导小组办公室（办公室、党委办公室）", "contactId": null, "kind": "step"},
    {"id": "outer", "label": "外部群体性突发事件应急领导小组办公室（公共关系部）", "contactId": null, "kind": "step"},
    {"id": "special", "label": "群体性突发事件应急领导小组", "contactId": null, "kind": "step"},
    {"id": "judge-fatal", "label": "亡人、火灾爆炸", "contactId": null, "kind": "decision"}
  ],
  "edges": [
    {"id": "scene-unit", "source": "scene", "target": "unit", "side": "down", "label": "5分钟", "reports": [
      {"id": "phone", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
    ]},
    {"id": "scene-local", "source": "scene", "target": "local", "side": "right", "label": "第一时间", "reports": []},
    {"id": "unit-local", "source": "unit", "target": "local", "side": "right", "label": "第一时间", "reports": []},
    {"id": "unit-duty", "source": "unit", "target": "duty", "side": "down", "label": "10分钟", "reports": [
      {"id": "phone", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 10, "from": "intake"}},
      {"id": "final", "kind": "final", "whenLevel": "", "limit": {"type": "when_closed"}}
    ]},
    {"id": "duty-judge-larger", "source": "duty", "target": "judge-larger", "side": "down", "label": "", "reports": []},
    {"id": "judge-larger-office", "source": "judge-larger", "target": "companyOffice", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "judge-larger-inner", "source": "judge-larger", "target": "inner", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "judge-larger-outer", "source": "judge-larger", "target": "outer", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "judge-larger-no", "source": "judge-larger", "target": "end-larger", "side": "left", "label": "不符合", "reports": []},
    {"id": "office-special", "source": "companyOffice", "target": "special", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "inner-special", "source": "inner", "target": "special", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "outer-special", "source": "outer", "target": "special", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "special-company", "source": "special", "target": "company", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "duty-judge-ii", "source": "duty", "target": "judge-ii", "side": "right", "label": "", "reports": []},
    {"id": "judge-ii-company", "source": "judge-ii", "target": "company", "side": "down", "label": "立即汇报", "reports": []},
    {"id": "company-group-duty", "source": "company", "target": "groupDuty", "side": "down", "label": "10分钟", "reports": [
      {"id": "phone", "kind": "initial", "whenLevel": "II", "limit": {"type": "minutes", "minutes": 10, "from": "intake"}}
    ]},
    {"id": "company-group-dept", "source": "company", "target": "groupDept", "side": "down", "label": "10分钟", "reports": [
      {"id": "phone", "kind": "initial", "whenLevel": "II", "limit": {"type": "minutes", "minutes": 10, "from": "intake"}}
    ]},
    {"id": "duty-judge-fatal", "source": "duty", "target": "judge-fatal", "side": "left", "label": "", "reports": []},
    {"id": "fatal-company", "source": "judge-fatal", "target": "company", "side": "down", "label": "5分钟内上报", "reports": [
      {"id": "fatal", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
    ]}
  ]
}
$flow16$::jsonb,
        true)
WHERE plan.id = 16
  AND plan.deleted = false
  AND plan.custom_fields->'information_report_flow' IS NULL;
