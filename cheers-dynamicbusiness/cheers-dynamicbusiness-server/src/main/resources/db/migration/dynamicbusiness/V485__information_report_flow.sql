-- 车辆交通、公共卫生的图4-1。框是图上的单位。一条线上的每一条上报写种类和时限。
-- 公司应急值班室、集团公司应急值班室分别选中紧急通讯录 93、92。别的框还没有对应记录，不补。
-- 章节里的 30 分钟书面、初报后 3 小时、每日 6:00/16:00、接到报送后 10 分钟、1 小时书面、
-- 初报后 4 小时、每日 7:00/17:00，写在图上同一条线的上报里。线的字仍是图上印的。
-- 终报、越级不在这里起分钟。别的预案没有这张图，不画。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        replace($flow$
{
          "nodes": [
            {"id": "scene", "label": "突发事件现场", "contactId": null},
            {"id": "unit", "label": "所属单位应急领导小组", "contactId": null},
            {"id": "local", "label": "地方相关部门", "contactId": null},
            {"id": "duty", "label": "公司应急值班室", "contactId": 93},
            {"id": "quality", "label": "质量安全环保部", "contactId": null},
            {"id": "special", "label": "SPECIAL_LABEL", "contactId": null},
            {"id": "company", "label": "公司应急领导小组", "contactId": null},
            {"id": "groupDuty", "label": "集团公司应急值班室", "contactId": 92},
            {"id": "groupDept", "label": "集团公司归口管理部门", "contactId": null}
          ],
          "edges": [
            {"id": "scene-local", "source": "scene", "target": "local", "side": "right", "label": "1小时 正常报送", "reports": [
              {"id": "written", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "scene-unit", "source": "scene", "target": "unit", "side": "down", "label": "5分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
            ]},
            {"id": "unit-local", "source": "unit", "target": "local", "side": "right", "label": "1小时", "reports": [
              {"id": "written", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "unit-duty", "source": "unit", "target": "duty", "side": "down", "label": "5分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}},
              {"id": "written", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 30, "from": "intake"}},
              {"id": "follow-3h", "kind": "followup", "whenLevel": "", "limit": {"type": "minutes", "minutes": 180, "from": "initial_report"}},
              {"id": "follow-daily", "kind": "followup", "whenLevel": "", "limit": {"type": "daily", "times": ["06:00", "16:00"]}}
            ]},
            {"id": "duty-quality", "source": "duty", "target": "quality", "side": "down", "label": "", "reports": []},
            {"id": "quality-special", "source": "quality", "target": "special", "side": "down", "label": "", "reports": []},
            {"id": "special-company", "source": "special", "target": "company", "side": "down", "label": "Ⅱ级", "reports": []},
            {"id": "company-group-duty", "source": "company", "target": "groupDuty", "side": "down", "label": "初报 10分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "intake"}},
              {"id": "after-unit", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "received_report"}},
              {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "company-group-dept", "source": "company", "target": "groupDept", "side": "right", "label": "续报、终报", "reports": [
              {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
              {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}},
              {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
            ]},
            {"id": "scene-group-skip", "source": "scene", "target": "groupDuty", "side": "left", "label": "越级", "reports": [
              {"id": "skip", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "when_closed"}}
            ]},
            {"id": "scene-company-fatal", "source": "scene", "target": "company", "side": "left", "label": "亡人、火灾爆炸 5分钟", "reports": [
              {"id": "fatal", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
            ]}
          ]
}
$flow$::text, 'SPECIAL_LABEL', '车辆交通专项预案领导小组')::jsonb,
        true)
WHERE id = 12
  AND deleted = false;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        replace($flow$
{
          "nodes": [
            {"id": "scene", "label": "突发事件现场", "contactId": null},
            {"id": "unit", "label": "所属单位应急领导小组", "contactId": null},
            {"id": "local", "label": "地方相关部门", "contactId": null},
            {"id": "duty", "label": "公司应急值班室", "contactId": 93},
            {"id": "quality", "label": "质量安全环保部", "contactId": null},
            {"id": "special", "label": "SPECIAL_LABEL", "contactId": null},
            {"id": "company", "label": "公司应急领导小组", "contactId": null},
            {"id": "groupDuty", "label": "集团公司应急值班室", "contactId": 92},
            {"id": "groupDept", "label": "集团公司归口管理部门", "contactId": null}
          ],
          "edges": [
            {"id": "scene-local", "source": "scene", "target": "local", "side": "right", "label": "1小时 正常报送", "reports": [
              {"id": "written", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "scene-unit", "source": "scene", "target": "unit", "side": "down", "label": "5分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
            ]},
            {"id": "unit-local", "source": "unit", "target": "local", "side": "right", "label": "1小时", "reports": [
              {"id": "written", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "unit-duty", "source": "unit", "target": "duty", "side": "down", "label": "5分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}},
              {"id": "written", "kind": "initial", "whenLevel": "", "limit": {"type": "minutes", "minutes": 30, "from": "intake"}},
              {"id": "follow-3h", "kind": "followup", "whenLevel": "", "limit": {"type": "minutes", "minutes": 180, "from": "initial_report"}},
              {"id": "follow-daily", "kind": "followup", "whenLevel": "", "limit": {"type": "daily", "times": ["06:00", "16:00"]}}
            ]},
            {"id": "duty-quality", "source": "duty", "target": "quality", "side": "down", "label": "", "reports": []},
            {"id": "quality-special", "source": "quality", "target": "special", "side": "down", "label": "", "reports": []},
            {"id": "special-company", "source": "special", "target": "company", "side": "down", "label": "Ⅱ级", "reports": []},
            {"id": "company-group-duty", "source": "company", "target": "groupDuty", "side": "down", "label": "初报 10分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "intake"}},
              {"id": "after-unit", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "received_report"}},
              {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "company-group-dept", "source": "company", "target": "groupDept", "side": "right", "label": "续报、终报", "reports": [
              {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
              {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}},
              {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
            ]},
            {"id": "scene-group-skip", "source": "scene", "target": "groupDuty", "side": "left", "label": "越级", "reports": [
              {"id": "skip", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "when_closed"}}
            ]},
            {"id": "scene-company-fatal", "source": "scene", "target": "company", "side": "left", "label": "亡人、火灾爆炸 5分钟", "reports": [
              {"id": "fatal", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
            ]}
          ]
}
$flow$::text, 'SPECIAL_LABEL', '公司公共卫生应急领导小组')::jsonb,
        true)
WHERE id = 11
  AND deleted = false;
