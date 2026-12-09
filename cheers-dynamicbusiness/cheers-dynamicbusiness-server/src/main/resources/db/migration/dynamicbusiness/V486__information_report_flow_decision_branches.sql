-- 图 4-1 上的判断补全走向。菱形至少两条出路。达到的那条保留原来的边编号和时限。
-- 未达到的那条不起分钟。不增删上报单位。别的预案没有这张图，不画。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{information_report_flow}',
        replace($flow$
{
          "nodes": [
            {"id": "scene", "label": "突发事件现场", "contactId": null, "kind": "step"},
            {"id": "unit", "label": "所属单位应急领导小组", "contactId": null, "kind": "step"},
            {"id": "local", "label": "地方相关部门", "contactId": null, "kind": "step"},
            {"id": "duty", "label": "公司应急值班室", "contactId": 93, "kind": "step"},
            {"id": "quality", "label": "质量安全环保部", "contactId": null, "kind": "step"},
            {"id": "special", "label": "SPECIAL_LABEL", "contactId": null, "kind": "step"},
            {"id": "company", "label": "公司应急领导小组", "contactId": null, "kind": "step"},
            {"id": "groupDuty", "label": "集团公司应急值班室", "contactId": 92, "kind": "step"},
            {"id": "groupDept", "label": "集团公司归口管理部门", "contactId": null, "kind": "step"},
            {"id": "judge-skip", "label": "越级", "contactId": null, "kind": "decision"},
            {"id": "judge-fatal", "label": "亡人、火灾爆炸", "contactId": null, "kind": "decision"},
            {"id": "judge-ii", "label": "Ⅱ级", "contactId": null, "kind": "decision"},
            {"id": "judge-iii", "label": "Ⅲ级及以上", "contactId": null, "kind": "decision"},
            {"id": "end-skip", "label": "不越级", "contactId": null, "kind": "end"},
            {"id": "end-fatal", "label": "不走此捷径", "contactId": null, "kind": "end"},
            {"id": "end-iii", "label": "不向集团报告", "contactId": null, "kind": "end"}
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
            {"id": "quality-judge-ii", "source": "quality", "target": "judge-ii", "side": "down", "label": "", "reports": []},
            {"id": "judge-ii-company", "source": "judge-ii", "target": "company", "side": "right", "label": "是", "reports": []},
            {"id": "judge-ii-special", "source": "judge-ii", "target": "special", "side": "down", "label": "否", "reports": []},
            {"id": "special-company", "source": "special", "target": "company", "side": "down", "label": "", "reports": []},
            {"id": "company-judge-iii", "source": "company", "target": "judge-iii", "side": "down", "label": "", "reports": []},
            {"id": "company-group-duty", "source": "judge-iii", "target": "groupDuty", "side": "down", "label": "初报 10分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "intake"}},
              {"id": "after-unit", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "received_report"}},
              {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "company-group-dept", "source": "judge-iii", "target": "groupDept", "side": "right", "label": "续报、终报", "reports": [
              {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
              {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}},
              {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
            ]},
            {"id": "judge-iii-no", "source": "judge-iii", "target": "end-iii", "side": "left", "label": "否", "reports": []},
            {"id": "scene-to-skip", "source": "scene", "target": "judge-skip", "side": "left", "label": "", "reports": []},
            {"id": "scene-group-skip", "source": "judge-skip", "target": "groupDuty", "side": "down", "label": "是", "reports": [
              {"id": "skip", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "when_closed"}}
            ]},
            {"id": "judge-skip-no", "source": "judge-skip", "target": "end-skip", "side": "left", "label": "否", "reports": []},
            {"id": "scene-to-fatal", "source": "scene", "target": "judge-fatal", "side": "left", "label": "", "reports": []},
            {"id": "scene-company-fatal", "source": "judge-fatal", "target": "company", "side": "right", "label": "5分钟", "reports": [
              {"id": "fatal", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
            ]},
            {"id": "judge-fatal-no", "source": "judge-fatal", "target": "end-fatal", "side": "left", "label": "否", "reports": []}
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
            {"id": "scene", "label": "突发事件现场", "contactId": null, "kind": "step"},
            {"id": "unit", "label": "所属单位应急领导小组", "contactId": null, "kind": "step"},
            {"id": "local", "label": "地方相关部门", "contactId": null, "kind": "step"},
            {"id": "duty", "label": "公司应急值班室", "contactId": 93, "kind": "step"},
            {"id": "quality", "label": "质量安全环保部", "contactId": null, "kind": "step"},
            {"id": "special", "label": "SPECIAL_LABEL", "contactId": null, "kind": "step"},
            {"id": "company", "label": "公司应急领导小组", "contactId": null, "kind": "step"},
            {"id": "groupDuty", "label": "集团公司应急值班室", "contactId": 92, "kind": "step"},
            {"id": "groupDept", "label": "集团公司归口管理部门", "contactId": null, "kind": "step"},
            {"id": "judge-skip", "label": "越级", "contactId": null, "kind": "decision"},
            {"id": "judge-fatal", "label": "亡人、火灾爆炸", "contactId": null, "kind": "decision"},
            {"id": "judge-ii", "label": "Ⅱ级", "contactId": null, "kind": "decision"},
            {"id": "judge-iii", "label": "Ⅲ级及以上", "contactId": null, "kind": "decision"},
            {"id": "end-skip", "label": "不越级", "contactId": null, "kind": "end"},
            {"id": "end-fatal", "label": "不走此捷径", "contactId": null, "kind": "end"},
            {"id": "end-iii", "label": "不向集团报告", "contactId": null, "kind": "end"}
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
            {"id": "quality-judge-ii", "source": "quality", "target": "judge-ii", "side": "down", "label": "", "reports": []},
            {"id": "judge-ii-company", "source": "judge-ii", "target": "company", "side": "right", "label": "是", "reports": []},
            {"id": "judge-ii-special", "source": "judge-ii", "target": "special", "side": "down", "label": "否", "reports": []},
            {"id": "special-company", "source": "special", "target": "company", "side": "down", "label": "", "reports": []},
            {"id": "company-judge-iii", "source": "company", "target": "judge-iii", "side": "down", "label": "", "reports": []},
            {"id": "company-group-duty", "source": "judge-iii", "target": "groupDuty", "side": "down", "label": "初报 10分钟", "reports": [
              {"id": "phone", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "intake"}},
              {"id": "after-unit", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 10, "from": "received_report"}},
              {"id": "written", "kind": "initial", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 60, "from": "intake"}}
            ]},
            {"id": "company-group-dept", "source": "judge-iii", "target": "groupDept", "side": "right", "label": "续报、终报", "reports": [
              {"id": "follow-4h", "kind": "followup", "whenLevel": "III+", "limit": {"type": "minutes", "minutes": 240, "from": "initial_report"}},
              {"id": "follow-daily", "kind": "followup", "whenLevel": "III+", "limit": {"type": "daily", "times": ["07:00", "17:00"]}},
              {"id": "final", "kind": "final", "whenLevel": "III+", "limit": {"type": "when_closed"}}
            ]},
            {"id": "judge-iii-no", "source": "judge-iii", "target": "end-iii", "side": "left", "label": "否", "reports": []},
            {"id": "scene-to-skip", "source": "scene", "target": "judge-skip", "side": "left", "label": "", "reports": []},
            {"id": "scene-group-skip", "source": "judge-skip", "target": "groupDuty", "side": "down", "label": "是", "reports": [
              {"id": "skip", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "when_closed"}}
            ]},
            {"id": "judge-skip-no", "source": "judge-skip", "target": "end-skip", "side": "left", "label": "否", "reports": []},
            {"id": "scene-to-fatal", "source": "scene", "target": "judge-fatal", "side": "left", "label": "", "reports": []},
            {"id": "scene-company-fatal", "source": "judge-fatal", "target": "company", "side": "right", "label": "5分钟", "reports": [
              {"id": "fatal", "kind": "escalate", "whenLevel": "escalate", "limit": {"type": "minutes", "minutes": 5, "from": "intake"}}
            ]},
            {"id": "judge-fatal-no", "source": "judge-fatal", "target": "end-fatal", "side": "left", "label": "否", "reports": []}
          ]
}
$flow$::text, 'SPECIAL_LABEL', '公司公共卫生应急领导小组')::jsonb,
        true)
WHERE id = 11
  AND deleted = false;
