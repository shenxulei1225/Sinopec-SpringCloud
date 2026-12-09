-- 还没画应急流程图的预案，按各自正文补上。已经有框的不覆盖。
-- 群体性突发事件用已经录入的基本流程图。
-- 公共文化、网络、车辆、生产安全用各自正文里的响应程序。
-- 管廊各专项预案按运营手册的响应程序：接警、判断、启动、指挥、行动、调配、避险、事态控制、扩大应急、终止、后期处置。
-- 预警可以再进入应急响应。应急终止之后进入后期处置。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS target
SET custom_fields = jsonb_set(
        COALESCE(target.custom_fields, '{}'::jsonb),
        '{response_flow_graph}',
        source.custom_fields->'response_flow_graph',
        true),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_emergentcy_plan_t1 AS source
WHERE source.id = 11
  AND target.id = 16
  AND target.deleted = false
  AND jsonb_array_length(COALESCE(target.custom_fields->'response_flow_graph'->'nodes', '[]'::jsonb)) = 0;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{response_flow_graph}',
        $flow${
  "nodes": [
    {"id": "start", "kind": "start", "label": "发现事故预兆或事故发生", "stage": "", "items": []},
    {"id": "report", "kind": "step", "label": "信息接报", "stage": "", "items": []},
    {"id": "judge", "kind": "step", "label": "信息处置与研判", "stage": "", "items": []},
    {"id": "gate", "kind": "decision", "label": "是否达到启动条件", "stage": "", "items": []},
    {"id": "warn", "kind": "step", "label": "预警", "stage": "warning", "items": []},
    {"id": "relieve", "kind": "decision", "label": "是否解除预警", "stage": "", "items": []},
    {"id": "warnEnd", "kind": "end", "label": "预警解除", "stage": "", "items": []},
    {"id": "respond", "kind": "step", "label": "应急启动", "stage": "response", "items": []},
    {"id": "respondList", "kind": "list", "label": "响应事项", "stage": "", "items": [
      "报告集团公司和政府部门",
      "协调应急资源（专家、应急队伍和物资装备）",
      "应急过程后勤及财力保障",
      "警戒疏散",
      "信息公开",
      "医疗救治",
      "现场监测",
      "应急处置",
      "技术支持",
      "工程抢险",
      "环保措施"
    ]},
    {"id": "check", "kind": "decision", "label": "事态发展得到控制", "stage": "", "items": []},
    {"id": "aid", "kind": "step", "label": "请求增援", "stage": "", "items": []},
    {"id": "expand", "kind": "step", "label": "扩大应急", "stage": "", "items": []},
    {"id": "end", "kind": "end", "label": "应急终止", "stage": "", "items": []},
    {"id": "after", "kind": "step", "label": "后期处理", "stage": "aftermath", "items": []}
  ],
  "edges": [
    {"id": "e1", "source": "start", "target": "report", "label": "", "side": "down"},
    {"id": "e2", "source": "report", "target": "judge", "label": "", "side": "down"},
    {"id": "e3", "source": "judge", "target": "gate", "label": "", "side": "down"},
    {"id": "e4", "source": "gate", "target": "warn", "label": "未达到启动条件", "side": "left"},
    {"id": "e5", "source": "warn", "target": "relieve", "label": "", "side": "down"},
    {"id": "e6", "source": "relieve", "target": "warnEnd", "label": "Y", "side": "down"},
    {"id": "e7", "source": "relieve", "target": "warn", "label": "N", "side": "up"},
    {"id": "e8", "source": "warn", "target": "respond", "label": "达到应急启动条件", "side": "right"},
    {"id": "e9", "source": "gate", "target": "respond", "label": "达到启动条件", "side": "down"},
    {"id": "e10", "source": "respond", "target": "respondList", "label": "", "side": "right"},
    {"id": "e11", "source": "respond", "target": "check", "label": "", "side": "down"},
    {"id": "e12", "source": "check", "target": "end", "label": "Y", "side": "down"},
    {"id": "e13", "source": "check", "target": "aid", "label": "N", "side": "right"},
    {"id": "e14", "source": "aid", "target": "expand", "label": "", "side": "up"},
    {"id": "e15", "source": "expand", "target": "respond", "label": "", "side": "left"},
    {"id": "e16", "source": "end", "target": "after", "label": "", "side": "down"}
  ]
}$flow$::jsonb,
        true),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 13
  AND jsonb_array_length(COALESCE(custom_fields->'response_flow_graph'->'nodes', '[]'::jsonb)) = 0;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{response_flow_graph}',
        $flow${
  "nodes": [
    {"id": "start", "kind": "start", "label": "发现网络与信息系统安全事件", "stage": "", "items": []},
    {"id": "early", "kind": "step", "label": "先期处置", "stage": "", "items": []},
    {"id": "warn", "kind": "step", "label": "发布警告", "stage": "warning", "items": [
      "按事件分类和分级设定预警指标",
      "达到阈值时判断影响程度和范围，初步判定级别并报告",
      "向用户、管理人员及相关方发布警告，告知避免和减轻危害的措施"
    ]},
    {"id": "respond", "kind": "step", "label": "启动本预案", "stage": "response", "items": []},
    {"id": "respondList", "kind": "list", "label": "响应事项", "stage": "", "items": [
      "立即组织召开会议，研究部署应急救援工作",
      "跟踪掌握事件发展动态及现场抢险进展情况",
      "协调应急物资装备等应急资源",
      "向应急领导小组报告事件信息并落实指令"
    ]},
    {"id": "release", "kind": "step", "label": "解除应急状态", "stage": "", "items": []},
    {"id": "after", "kind": "step", "label": "后期处置", "stage": "aftermath", "items": []}
  ],
  "edges": [
    {"id": "e1", "source": "start", "target": "early", "label": "", "side": "down"},
    {"id": "e2", "source": "early", "target": "warn", "label": "", "side": "left"},
    {"id": "e3", "source": "warn", "target": "respond", "label": "达到应急启动条件", "side": "right"},
    {"id": "e4", "source": "early", "target": "respond", "label": "达到启动条件", "side": "down"},
    {"id": "e5", "source": "respond", "target": "respondList", "label": "", "side": "right"},
    {"id": "e6", "source": "respond", "target": "release", "label": "", "side": "down"},
    {"id": "e7", "source": "release", "target": "after", "label": "", "side": "down"}
  ]
}$flow$::jsonb,
        true),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 10
  AND jsonb_array_length(COALESCE(custom_fields->'response_flow_graph'->'nodes', '[]'::jsonb)) = 0;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{response_flow_graph}',
        $flow${
  "nodes": [
    {"id": "start", "kind": "start", "label": "发现车辆交通突发事件", "stage": "", "items": []},
    {"id": "report", "kind": "step", "label": "信息接报和研判", "stage": "", "items": []},
    {"id": "gate", "kind": "decision", "label": "是否达到启动条件", "stage": "", "items": []},
    {"id": "warn", "kind": "step", "label": "预警", "stage": "warning", "items": []},
    {"id": "warnList", "kind": "list", "label": "预警事项", "stage": "", "items": [
      "所属单位已发生Ⅲ级及以上事件，或国家、省市发布可能发生Ⅱ级及以上事件的预警，或政府部门要求做好准备时，经应急领导小组决定进入预警。",
      "质量安全环保部收集事件信息，上报专项应急领导小组办公室，并跟踪应急行动进展。",
      "专项领导小组指导各部门和所属单位做好准备。必要时召开准备会，并做好启动公司级响应的准备。",
      "所属单位传递预警信息，召开应急会议，向领导小组办公室汇报现场情况，协调专家、队伍和物资。",
      "检查24小时应急通讯、抢修物资和撤离路线，确认危险区域人员分布。",
      "确认为Ⅳ级及以下、已进入正常处置且没有升级风险时，质量安全环保部申请解除预警，并跟踪到终报。"
    ]},
    {"id": "respond", "kind": "step", "label": "应急响应", "stage": "response", "items": []},
    {"id": "respondList", "kind": "list", "label": "响应事项", "stage": "", "items": [
      "同车人员先撤到安全区域，开启应急灯并设置警示标志。",
      "人员被困时拨打消防和交通报警电话，在确保自身安全的情况下自救或救援。车辆坠河时立即破窗自救。",
      "保护现场。交警到达后协助划定警戒区域，配合交通管制，保证救援道路畅通。",
      "信息报送集团公司。经集团公司确认后，由集团公司应急领导小组决定启动响应。",
      "初报后3小时内续报，每日6:00、16:00更新。"
    ]},
    {"id": "check", "kind": "decision", "label": "事态发展得到控制", "stage": "", "items": []},
    {"id": "aid", "kind": "step", "label": "请求扩大应急", "stage": "", "items": []},
    {"id": "expand", "kind": "step", "label": "扩大应急", "stage": "", "items": []},
    {"id": "end", "kind": "end", "label": "应急响应终止", "stage": "", "items": []},
    {"id": "after", "kind": "step", "label": "后期处置", "stage": "aftermath", "items": []}
  ],
  "edges": [
    {"id": "e1", "source": "start", "target": "report", "label": "", "side": "down"},
    {"id": "e2", "source": "report", "target": "gate", "label": "", "side": "down"},
    {"id": "e3", "source": "gate", "target": "warn", "label": "达到预警启动条件", "side": "left"},
    {"id": "e4", "source": "warn", "target": "warnList", "label": "", "side": "left"},
    {"id": "e5", "source": "warn", "target": "respond", "label": "达到应急启动条件", "side": "right"},
    {"id": "e6", "source": "gate", "target": "respond", "label": "达到应急启动条件", "side": "down"},
    {"id": "e7", "source": "respond", "target": "respondList", "label": "", "side": "right"},
    {"id": "e8", "source": "respond", "target": "check", "label": "", "side": "down"},
    {"id": "e9", "source": "check", "target": "end", "label": "Y", "side": "down"},
    {"id": "e10", "source": "check", "target": "aid", "label": "N", "side": "right"},
    {"id": "e11", "source": "aid", "target": "expand", "label": "", "side": "up"},
    {"id": "e12", "source": "expand", "target": "respond", "label": "", "side": "left"},
    {"id": "e13", "source": "end", "target": "after", "label": "", "side": "down"}
  ]
}$flow$::jsonb,
        true),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 12
  AND jsonb_array_length(COALESCE(custom_fields->'response_flow_graph'->'nodes', '[]'::jsonb)) = 0;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{response_flow_graph}',
        $flow${
  "nodes": [
    {"id": "start", "kind": "start", "label": "发现生产安全事故", "stage": "", "items": []},
    {"id": "report", "kind": "step", "label": "信息接报和研判", "stage": "", "items": []},
    {"id": "gate", "kind": "decision", "label": "是否达到启动条件", "stage": "", "items": []},
    {"id": "warn", "kind": "step", "label": "预警", "stage": "warning", "items": []},
    {"id": "warnList", "kind": "list", "label": "预警事项", "stage": "", "items": [
      "所属单位已发生Ⅲ级事件，或国家、省市发布可能发生Ⅱ级及以上事件的预警，或政府部门要求做好准备时，经公司应急领导小组决定进入预警。",
      "牵头部门收集事件信息，上报生产安全专项应急领导小组办公室，并跟踪应急行动进展。",
      "领导小组办公室把信息呈报专项领导小组，向机关部门下达预警指令，研判趋势并落实预警工作。",
      "专项领导小组指导各部门和所属单位做好准备。必要时召开准备会，并做好启动公司级响应的准备。",
      "确认为Ⅳ级及以下、已进入正常处置且没有升级风险时，牵头部门申请解除预警，并跟踪到终报。"
    ]},
    {"id": "respond", "kind": "step", "label": "应急响应", "stage": "response", "items": []},
    {"id": "respondList", "kind": "list", "label": "响应事项", "stage": "", "items": [
      "事发单位第一时间判断事件类型和级别，向公司应急值班室报告。",
      "达到Ⅲ级及以上时，15分钟内向集团公司应急值班室电话报告，1小时内书面报告。",
      "Ⅰ级由集团公司决定启动。公司落实集团公司和政府部门的要求。",
      "事发单位1小时内向当地安全生产监督部门报告人员伤亡、撤离和环境影响。",
      "所属单位按预案处置，防止危害扩大和次生事件。"
    ]},
    {"id": "check", "kind": "decision", "label": "事态发展得到控制", "stage": "", "items": []},
    {"id": "aid", "kind": "step", "label": "请求增援", "stage": "", "items": []},
    {"id": "expand", "kind": "step", "label": "扩大应急", "stage": "", "items": []},
    {"id": "end", "kind": "end", "label": "应急响应终止", "stage": "", "items": []},
    {"id": "after", "kind": "step", "label": "后期处置", "stage": "aftermath", "items": []}
  ],
  "edges": [
    {"id": "e1", "source": "start", "target": "report", "label": "", "side": "down"},
    {"id": "e2", "source": "report", "target": "gate", "label": "", "side": "down"},
    {"id": "e3", "source": "gate", "target": "warn", "label": "达到预警启动条件", "side": "left"},
    {"id": "e4", "source": "warn", "target": "warnList", "label": "", "side": "left"},
    {"id": "e5", "source": "warn", "target": "respond", "label": "达到应急启动条件", "side": "right"},
    {"id": "e6", "source": "gate", "target": "respond", "label": "达到应急启动条件", "side": "down"},
    {"id": "e7", "source": "respond", "target": "respondList", "label": "", "side": "right"},
    {"id": "e8", "source": "respond", "target": "check", "label": "", "side": "down"},
    {"id": "e9", "source": "check", "target": "end", "label": "Y", "side": "down"},
    {"id": "e10", "source": "check", "target": "aid", "label": "N", "side": "right"},
    {"id": "e11", "source": "aid", "target": "expand", "label": "", "side": "up"},
    {"id": "e12", "source": "expand", "target": "respond", "label": "", "side": "left"},
    {"id": "e13", "source": "end", "target": "after", "label": "", "side": "down"}
  ]
}$flow$::jsonb,
        true),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 14
  AND jsonb_array_length(COALESCE(custom_fields->'response_flow_graph'->'nodes', '[]'::jsonb)) = 0;

UPDATE dynamicbusiness.ent_emergentcy_plan_t123
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{response_flow_graph}',
        $flow${
  "nodes": [
    {"id": "start", "kind": "start", "label": "发现事故", "stage": "", "items": []},
    {"id": "intake", "kind": "step", "label": "接警", "stage": "", "items": []},
    {"id": "judge", "kind": "decision", "label": "警情判断", "stage": "", "items": []},
    {"id": "warn", "kind": "step", "label": "预警", "stage": "warning", "items": []},
    {"id": "startResp", "kind": "step", "label": "应急启动", "stage": "response", "items": []},
    {"id": "command", "kind": "step", "label": "应急指挥", "stage": "", "items": []},
    {"id": "action", "kind": "step", "label": "应急行动", "stage": "", "items": []},
    {"id": "resource", "kind": "step", "label": "资源调配", "stage": "", "items": []},
    {"id": "shelter", "kind": "step", "label": "应急避险", "stage": "", "items": []},
    {"id": "control", "kind": "step", "label": "事态控制", "stage": "", "items": []},
    {"id": "check", "kind": "decision", "label": "事态发展得到控制", "stage": "", "items": []},
    {"id": "expand", "kind": "step", "label": "扩大应急", "stage": "", "items": []},
    {"id": "end", "kind": "end", "label": "应急终止", "stage": "", "items": []},
    {"id": "after", "kind": "step", "label": "后期处置", "stage": "aftermath", "items": []}
  ],
  "edges": [
    {"id": "e1", "source": "start", "target": "intake", "label": "", "side": "down"},
    {"id": "e2", "source": "intake", "target": "judge", "label": "", "side": "down"},
    {"id": "e3", "source": "judge", "target": "warn", "label": "达到预警启动条件", "side": "left"},
    {"id": "e4", "source": "warn", "target": "startResp", "label": "达到应急启动条件", "side": "right"},
    {"id": "e5", "source": "judge", "target": "startResp", "label": "达到应急启动条件", "side": "down"},
    {"id": "e6", "source": "startResp", "target": "command", "label": "", "side": "down"},
    {"id": "e7", "source": "command", "target": "action", "label": "", "side": "down"},
    {"id": "e8", "source": "action", "target": "resource", "label": "", "side": "down"},
    {"id": "e9", "source": "resource", "target": "shelter", "label": "", "side": "down"},
    {"id": "e10", "source": "shelter", "target": "control", "label": "", "side": "down"},
    {"id": "e11", "source": "control", "target": "check", "label": "", "side": "down"},
    {"id": "e12", "source": "check", "target": "end", "label": "Y", "side": "down"},
    {"id": "e13", "source": "check", "target": "expand", "label": "N", "side": "right"},
    {"id": "e14", "source": "expand", "target": "control", "label": "", "side": "left"},
    {"id": "e15", "source": "end", "target": "after", "label": "", "side": "down"}
  ]
}$flow$::jsonb,
        true),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND jsonb_array_length(COALESCE(custom_fields->'response_flow_graph'->'nodes', '[]'::jsonb)) = 0;

-- 基本流程图补上两条：预警可以进入应急响应，应急终止之后进入后期处置。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        custom_fields,
        '{response_flow_graph,nodes}',
        (custom_fields->'response_flow_graph'->'nodes')
            || $node$[{"id":"after","kind":"step","label":"后期处置","stage":"aftermath","items":[]}]$node$::jsonb),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id IN (11, 15, 16)
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(custom_fields->'response_flow_graph'->'nodes') AS node
      WHERE node->>'id' = 'after');

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        custom_fields,
        '{response_flow_graph,nodes}',
        (
            SELECT jsonb_agg(
                CASE
                    WHEN node->>'id' = 'end' THEN jsonb_set(node, '{stage}', '""'::jsonb)
                    ELSE node
                END
                ORDER BY ordinality)
            FROM jsonb_array_elements(custom_fields->'response_flow_graph'->'nodes')
                WITH ORDINALITY AS listed(node, ordinality)
        )),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id IN (11, 15, 16);

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        custom_fields,
        '{response_flow_graph,edges}',
        (custom_fields->'response_flow_graph'->'edges')
            || $edge$[
              {"id":"e13","source":"warn","target":"respond","label":"达到应急启动条件","side":"right"},
              {"id":"e14","source":"end","target":"after","label":"","side":"down"}
            ]$edge$::jsonb),
    updater = 'V353',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id IN (11, 15, 16)
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(custom_fields->'response_flow_graph'->'edges') AS edge
      WHERE edge->>'id' = 'e14');
