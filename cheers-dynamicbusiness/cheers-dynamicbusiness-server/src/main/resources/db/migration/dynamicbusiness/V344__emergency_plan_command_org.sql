-- 按各预案自己的指挥图，写入 command_org_template。
-- 只写指挥小组和部门，以及席位要的职务。不写人，不写电话，不写邮箱。
-- 已经有指挥图的预案不覆盖。管廊专项没有自己的指挥图，这里不写。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "I-group",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "公司分管领导"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "成员",
              "postName": "公司职能部门、各所属单位负责人"
            }
          ]
        },
        {
          "id": "I-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "I-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）副主任"
            },
            {
              "role": "成员",
              "postName": "公司办公室（党委办公室）、公司职能部门及各所属单位信息（数字化）业务联系人"
            }
          ]
        },
        {
          "id": "I-depts",
          "name": "职能部门、所属单位",
          "secondName": "",
          "parentId": "I-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-tech",
          "name": "公司技术支持队伍",
          "secondName": "",
          "parentId": "I-depts",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "II-group",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "公司分管领导"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "成员",
              "postName": "公司职能部门、各所属单位负责人"
            }
          ]
        },
        {
          "id": "II-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "II-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）副主任"
            },
            {
              "role": "成员",
              "postName": "公司办公室（党委办公室）、公司职能部门及各所属单位信息（数字化）业务联系人"
            }
          ]
        },
        {
          "id": "II-depts",
          "name": "职能部门、所属单位",
          "secondName": "",
          "parentId": "II-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-tech",
          "name": "公司技术支持队伍",
          "secondName": "",
          "parentId": "II-depts",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "III-group",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "公司分管领导"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "成员",
              "postName": "公司职能部门、各所属单位负责人"
            }
          ]
        },
        {
          "id": "III-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "III-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）副主任"
            },
            {
              "role": "成员",
              "postName": "公司办公室（党委办公室）、公司职能部门及各所属单位信息（数字化）业务联系人"
            }
          ]
        },
        {
          "id": "III-depts",
          "name": "职能部门、所属单位",
          "secondName": "",
          "parentId": "III-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-tech",
          "name": "公司技术支持队伍",
          "secondName": "",
          "parentId": "III-depts",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "IV-group",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "公司分管领导"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "成员",
              "postName": "公司职能部门、各所属单位负责人"
            }
          ]
        },
        {
          "id": "IV-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）副主任"
            },
            {
              "role": "成员",
              "postName": "公司办公室（党委办公室）、公司职能部门及各所属单位信息（数字化）业务联系人"
            }
          ]
        },
        {
          "id": "IV-depts",
          "name": "职能部门、所属单位",
          "secondName": "",
          "parentId": "IV-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-tech",
          "name": "公司技术支持队伍",
          "secondName": "",
          "parentId": "IV-depts",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "V",
      "groups": [
        {
          "id": "V-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "V-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
          "secondName": "",
          "parentId": "V-group",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "公司分管领导"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "成员",
              "postName": "公司职能部门、各所属单位负责人"
            }
          ]
        },
        {
          "id": "V-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "V-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "办公室（党委办公室）主任"
            },
            {
              "role": "副主任",
              "postName": "办公室（党委办公室）副主任"
            },
            {
              "role": "成员",
              "postName": "公司办公室（党委办公室）、公司职能部门及各所属单位信息（数字化）业务联系人"
            }
          ]
        },
        {
          "id": "V-depts",
          "name": "职能部门、所属单位",
          "secondName": "",
          "parentId": "V-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "V-tech",
          "name": "公司技术支持队伍",
          "secondName": "",
          "parentId": "V-depts",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V344',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 10
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "I-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "secondName": "",
          "parentId": "I-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ]
        },
        {
          "id": "I-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "I-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "I-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "I-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "II-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "secondName": "",
          "parentId": "II-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ]
        },
        {
          "id": "II-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "II-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "II-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "II-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "III-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "secondName": "",
          "parentId": "III-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ]
        },
        {
          "id": "III-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "III-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "III-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "III-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ]
        },
        {
          "id": "IV-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "IV-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V344',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 11
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "I-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special",
          "name": "车辆交通突发事件应急领导小组",
          "secondName": "",
          "parentId": "I-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ]
        },
        {
          "id": "I-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "I-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "I-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "I-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "II-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special",
          "name": "车辆交通突发事件应急领导小组",
          "secondName": "",
          "parentId": "II-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ]
        },
        {
          "id": "II-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "II-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "II-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "II-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "III-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special",
          "name": "车辆交通突发事件应急领导小组",
          "secondName": "",
          "parentId": "III-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ]
        },
        {
          "id": "III-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "III-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "III-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "III-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special",
          "name": "车辆交通突发事件应急领导小组",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ]
        },
        {
          "id": "IV-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-lead",
          "name": "质量安全环保部",
          "secondName": "机关各部门",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "IV-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V344',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 12
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
          "secondName": "",
          "parentId": "I-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司企业文化工作分管领导"
            },
            {
              "role": "副组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "各职能部门相关业务负责人"
            }
          ]
        },
        {
          "id": "I-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "I-special",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ]
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "secondName": "",
          "parentId": "I-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-unit",
          "name": "所属单位应急领导小组",
          "secondName": "所属单位现场应急指挥部",
          "parentId": "I-office",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
          "secondName": "",
          "parentId": "II-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司企业文化工作分管领导"
            },
            {
              "role": "副组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "各职能部门相关业务负责人"
            }
          ]
        },
        {
          "id": "II-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "II-special",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ]
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "secondName": "",
          "parentId": "II-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-unit",
          "name": "所属单位应急领导小组",
          "secondName": "所属单位现场应急指挥部",
          "parentId": "II-office",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
          "secondName": "",
          "parentId": "III-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司企业文化工作分管领导"
            },
            {
              "role": "副组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "各职能部门相关业务负责人"
            }
          ]
        },
        {
          "id": "III-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "III-special",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ]
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "secondName": "",
          "parentId": "III-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-unit",
          "name": "所属单位应急领导小组",
          "secondName": "所属单位现场应急指挥部",
          "parentId": "III-office",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "公司企业文化工作分管领导"
            },
            {
              "role": "副组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "各职能部门相关业务负责人"
            }
          ]
        },
        {
          "id": "IV-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ]
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "secondName": "",
          "parentId": "IV-office",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-unit",
          "name": "所属单位应急领导小组",
          "secondName": "所属单位现场应急指挥部",
          "parentId": "IV-office",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V344',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 13
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "I-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special",
          "name": "公司各专项突发事件应急领导小组",
          "secondName": "",
          "parentId": "I-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special-office",
          "name": "公司各专项突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "I-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "I-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "I-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "II-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special",
          "name": "公司各专项突发事件应急领导小组",
          "secondName": "",
          "parentId": "II-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special-office",
          "name": "公司各专项突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "II-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "II-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "II-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "III-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special",
          "name": "公司各专项突发事件应急领导小组",
          "secondName": "",
          "parentId": "III-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special-office",
          "name": "公司各专项突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "III-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "III-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "III-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special",
          "name": "公司各专项突发事件应急领导小组",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special-office",
          "name": "公司各专项突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "IV-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V344',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 14
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "I-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special",
          "name": "自然灾害突发事件专项应急领导小组",
          "secondName": "",
          "parentId": "I-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "管道工程部、LNG工程部主管领导"
            },
            {
              "role": "副组长",
              "postName": "管道工程部、LNG工程部负责人"
            },
            {
              "role": "成员",
              "postName": "管道工程部、LNG工程部全体员工"
            }
          ]
        },
        {
          "id": "I-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "secondName": "",
          "parentId": "I-special",
          "attach": "right",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ]
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "I-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "I-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "II-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special",
          "name": "自然灾害突发事件专项应急领导小组",
          "secondName": "",
          "parentId": "II-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "管道工程部、LNG工程部主管领导"
            },
            {
              "role": "副组长",
              "postName": "管道工程部、LNG工程部负责人"
            },
            {
              "role": "成员",
              "postName": "管道工程部、LNG工程部全体员工"
            }
          ]
        },
        {
          "id": "II-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "secondName": "",
          "parentId": "II-special",
          "attach": "right",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ]
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "II-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "II-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "III-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special",
          "name": "自然灾害突发事件专项应急领导小组",
          "secondName": "",
          "parentId": "III-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "管道工程部、LNG工程部主管领导"
            },
            {
              "role": "副组长",
              "postName": "管道工程部、LNG工程部负责人"
            },
            {
              "role": "成员",
              "postName": "管道工程部、LNG工程部全体员工"
            }
          ]
        },
        {
          "id": "III-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "secondName": "",
          "parentId": "III-special",
          "attach": "right",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ]
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "III-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "III-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special",
          "name": "自然灾害突发事件专项应急领导小组",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "down",
          "duties": "",
          "seats": [
            {
              "role": "组长",
              "postName": "管道工程部、LNG工程部主管领导"
            },
            {
              "role": "副组长",
              "postName": "管道工程部、LNG工程部负责人"
            },
            {
              "role": "成员",
              "postName": "管道工程部、LNG工程部全体员工"
            }
          ]
        },
        {
          "id": "IV-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "right",
          "duties": "",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ]
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "IV-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V344',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 15
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        COALESCE(custom_fields, '{}'::jsonb),
        '{command_org_template}',
        $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "I-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special",
          "name": "公司群体性突发事件应急领导小组",
          "secondName": "",
          "parentId": "I-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-special-office",
          "name": "公司群体性突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "I-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "I-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "I-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "I-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "II-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special",
          "name": "公司群体性突发事件应急领导小组",
          "secondName": "",
          "parentId": "II-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-special-office",
          "name": "公司群体性突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "II-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "II-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "II-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "II-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "III-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special",
          "name": "公司群体性突发事件应急领导小组",
          "secondName": "",
          "parentId": "III-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-special-office",
          "name": "公司群体性突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "III-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "III-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "III-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "III-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "secondName": "",
          "parentId": "",
          "attach": "",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special",
          "name": "公司群体性突发事件应急领导小组",
          "secondName": "",
          "parentId": "IV-company",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-special-office",
          "name": "公司群体性突发事件应急领导小组办公室",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "secondName": "",
          "parentId": "IV-special",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "right",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-lead",
          "name": "牵头部门",
          "secondName": "机关各部门",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "secondName": "所属单位应急领导小组",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "secondName": "",
          "parentId": "IV-field",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "secondName": "",
          "parentId": "IV-duty",
          "attach": "down",
          "duties": "",
          "seats": []
        }
      ]
    }
  ]
}$cmdorg$::jsonb,
        true),
    updater = 'V344',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id = 16
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv
      WHERE jsonb_array_length(COALESCE(lv->'groups', '[]'::jsonb)) > 0
  );
