-- 公共卫生、自然灾害两份预案的应急响应基本流程图，按原图的左右分支重排。
-- 预警在判断左侧，响应事项在应急响应右侧。已经改过这张图的不覆盖。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{response_flow_graph}',
        $flow${
  "nodes": [
    {
      "id": "start",
      "kind": "start",
      "label": "发现事件预兆或事件发生",
      "stage": "",
      "items": []
    },
    {
      "id": "report",
      "kind": "step",
      "label": "信息接报和研判",
      "stage": "",
      "items": []
    },
    {
      "id": "gate",
      "kind": "decision",
      "label": "是否达到启动条件",
      "stage": "",
      "items": []
    },
    {
      "id": "warn",
      "kind": "step",
      "label": "预警",
      "stage": "warning",
      "items": []
    },
    {
      "id": "warnList",
      "kind": "list",
      "label": "预警事项",
      "stage": "",
      "items": [
        "通报信息，落实指令",
        "指导现场应急处置",
        "建立应急通讯",
        "协调、调配应急资源",
        "准备信息报告和发布材料"
      ]
    },
    {
      "id": "respond",
      "kind": "step",
      "label": "应急响应",
      "stage": "response",
      "items": []
    },
    {
      "id": "respondList",
      "kind": "list",
      "label": "响应事项",
      "stage": "",
      "items": [
        "召开应急会议",
        "报告集团公司和政府部门",
        "协调应急资源（专家、应急队伍和物资装备）",
        "发布信息、派驻现场人员",
        "建立应急通讯"
      ]
    },
    {
      "id": "control",
      "kind": "step",
      "label": "现场控制",
      "stage": "",
      "items": []
    },
    {
      "id": "check",
      "kind": "decision",
      "label": "事态发展得到控制",
      "stage": "",
      "items": []
    },
    {
      "id": "end",
      "kind": "end",
      "label": "应急终止",
      "stage": "closed",
      "items": []
    },
    {
      "id": "aid",
      "kind": "step",
      "label": "请求增援",
      "stage": "",
      "items": []
    },
    {
      "id": "expand",
      "kind": "step",
      "label": "扩大应急",
      "stage": "",
      "items": []
    }
  ],
  "edges": [
    {
      "id": "e1",
      "source": "start",
      "target": "report",
      "label": "",
      "side": "down"
    },
    {
      "id": "e2",
      "source": "report",
      "target": "gate",
      "label": "",
      "side": "down"
    },
    {
      "id": "e3",
      "source": "gate",
      "target": "warn",
      "label": "达到预警启动条件",
      "side": "left"
    },
    {
      "id": "e4",
      "source": "warn",
      "target": "warnList",
      "label": "",
      "side": "left"
    },
    {
      "id": "e5",
      "source": "gate",
      "target": "respond",
      "label": "达到应急启动条件",
      "side": "down"
    },
    {
      "id": "e6",
      "source": "respond",
      "target": "respondList",
      "label": "",
      "side": "right"
    },
    {
      "id": "e7",
      "source": "respond",
      "target": "control",
      "label": "",
      "side": "down"
    },
    {
      "id": "e8",
      "source": "control",
      "target": "check",
      "label": "",
      "side": "down"
    },
    {
      "id": "e9",
      "source": "check",
      "target": "end",
      "label": "Y",
      "side": "down"
    },
    {
      "id": "e10",
      "source": "check",
      "target": "aid",
      "label": "N",
      "side": "right"
    },
    {
      "id": "e11",
      "source": "aid",
      "target": "expand",
      "label": "",
      "side": "up"
    },
    {
      "id": "e12",
      "source": "expand",
      "target": "control",
      "label": "",
      "side": "left"
    }
  ]
}$flow$::jsonb,
        true),
    updater = 'V349',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id IN (11, 15)
  AND EXISTS (
    SELECT 1
    FROM jsonb_array_elements(COALESCE(custom_fields->'response_flow_graph'->'nodes', '[]'::jsonb)) AS node
    WHERE node->>'id' = 'warn' AND node->>'kind' = 'list'
  );
