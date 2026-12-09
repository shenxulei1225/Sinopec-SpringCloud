-- 管廊九份专项预案写明指挥机构同项目公司综合预案。
-- 按运营手册 10.4.2 写入应急救援领导小组及其下设机构。只写到等级「应急响应」。
-- 不写人，不写电话。已经有指挥图的不覆盖。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t123
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "response",
      "groups": [
        {
          "id": "response-lead",
          "name": "应急救援领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "组长指挥，副组长协助。",
          "seats": [
            {
              "role": "组长",
              "postName": "项目负责人"
            },
            {
              "role": "副组长",
              "postName": "安全负责人"
            },
            {
              "role": "组员",
              "postName": "技术负责人、各班组负责人"
            }
          ]
        },
        {
          "id": "response-office",
          "name": "应急救援办公室",
          "secondName": "",
          "parentId": "response-lead",
          "attach": "down",
          "duties": "设在安全监督部门，负责项目范围内应急事故救援的具体工作。",
          "seats": []
        },
        {
          "id": "response-rescue",
          "name": "抢险救援组",
          "secondName": "维护管理部",
          "parentId": "response-lead",
          "attach": "down",
          "duties": "维持事故现场秩序，保护现场，抢救遇险人员。",
          "seats": []
        },
        {
          "id": "response-liaison",
          "name": "对外联络组",
          "secondName": "综合办公室",
          "parentId": "response-lead",
          "attach": "down",
          "duties": "对外联系求援，报告情况，传达上级指示。",
          "seats": []
        },
        {
          "id": "response-guard",
          "name": "现场警戒组",
          "secondName": "安全监督部门",
          "parentId": "response-lead",
          "attach": "down",
          "duties": "负责事故区域外围警戒。",
          "seats": []
        },
        {
          "id": "response-invest",
          "name": "事故调查组",
          "secondName": "安全监督部门",
          "parentId": "response-lead",
          "attach": "down",
          "duties": "配合上级部门查清事故原因和责任。",
          "seats": []
        },
        {
          "id": "response-after",
          "name": "善后处理组",
          "secondName": "安全监督部、人力资源部、综合办公室",
          "parentId": "response-lead",
          "attach": "down",
          "duties": "负责伤亡人员家属的安抚和善后。",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V345',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id IN (2, 3, 4, 5, 6, 7, 8, 9, 10)
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );
