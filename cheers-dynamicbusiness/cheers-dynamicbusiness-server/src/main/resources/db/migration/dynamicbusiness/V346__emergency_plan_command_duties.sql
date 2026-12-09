-- 按预案原文补指挥图上各岗位的职责和席位。
-- 已写过职责的预案不覆盖。不写人，不写电话，不写邮箱。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{command_org_template}', $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "I-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "负责组织公司网络与信息系统安全突发事件的应急处置。组织落实集团公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "I-group",
          "secondName": ""
        },
        {
          "id": "I-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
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
          ],
          "attach": "down",
          "duties": "负责处置公司网络与信息系统安全突发事件。组织落实公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-depts",
          "name": "职能部门、所属单位",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-office",
          "secondName": ""
        },
        {
          "id": "I-tech",
          "name": "公司技术支持队伍",
          "seats": [],
          "attach": "down",
          "duties": "网络与信息系统的建设与运维单位。编制、维护和管理应急预案。承担日常巡检、备份和日志保存。负责应急处置测试并参与演练。事件发生时做应急处置和损害评估，落实基础物资保障，协助灾难恢复，并做应急总结和归档。",
          "parentId": "I-depts",
          "secondName": ""
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "II-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "负责组织公司网络与信息系统安全突发事件的应急处置。组织落实集团公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "II-group",
          "secondName": ""
        },
        {
          "id": "II-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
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
          ],
          "attach": "down",
          "duties": "负责处置公司网络与信息系统安全突发事件。组织落实公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-depts",
          "name": "职能部门、所属单位",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-office",
          "secondName": ""
        },
        {
          "id": "II-tech",
          "name": "公司技术支持队伍",
          "seats": [],
          "attach": "down",
          "duties": "网络与信息系统的建设与运维单位。编制、维护和管理应急预案。承担日常巡检、备份和日志保存。负责应急处置测试并参与演练。事件发生时做应急处置和损害评估，落实基础物资保障，协助灾难恢复，并做应急总结和归档。",
          "parentId": "II-depts",
          "secondName": ""
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "III-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "负责组织公司网络与信息系统安全突发事件的应急处置。组织落实集团公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "III-group",
          "secondName": ""
        },
        {
          "id": "III-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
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
          ],
          "attach": "down",
          "duties": "负责处置公司网络与信息系统安全突发事件。组织落实公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-depts",
          "name": "职能部门、所属单位",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-office",
          "secondName": ""
        },
        {
          "id": "III-tech",
          "name": "公司技术支持队伍",
          "seats": [],
          "attach": "down",
          "duties": "网络与信息系统的建设与运维单位。编制、维护和管理应急预案。承担日常巡检、备份和日志保存。负责应急处置测试并参与演练。事件发生时做应急处置和损害评估，落实基础物资保障，协助灾难恢复，并做应急总结和归档。",
          "parentId": "III-depts",
          "secondName": ""
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "IV-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "负责组织公司网络与信息系统安全突发事件的应急处置。组织落实集团公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "IV-group",
          "secondName": ""
        },
        {
          "id": "IV-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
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
          ],
          "attach": "down",
          "duties": "负责处置公司网络与信息系统安全突发事件。组织落实公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-depts",
          "name": "职能部门、所属单位",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-office",
          "secondName": ""
        },
        {
          "id": "IV-tech",
          "name": "公司技术支持队伍",
          "seats": [],
          "attach": "down",
          "duties": "网络与信息系统的建设与运维单位。编制、维护和管理应急预案。承担日常巡检、备份和日志保存。负责应急处置测试并参与演练。事件发生时做应急处置和损害评估，落实基础物资保障，协助灾难恢复，并做应急总结和归档。",
          "parentId": "IV-depts",
          "secondName": ""
        }
      ]
    },
    {
      "level": "V",
      "groups": [
        {
          "id": "V-group",
          "name": "集团公司网络与信息系统安全突发事件应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "V-company",
          "name": "公司网络与信息系统安全突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "负责组织公司网络与信息系统安全突发事件的应急处置。组织落实集团公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "V-group",
          "secondName": ""
        },
        {
          "id": "V-office",
          "name": "公司网络与信息系统安全突发事件应急领导小组办公室",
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
          ],
          "attach": "down",
          "duties": "负责处置公司网络与信息系统安全突发事件。组织落实公司网络与信息系统安全突发事件应急领导小组下达的应急工作指示和要求。",
          "parentId": "V-company",
          "secondName": ""
        },
        {
          "id": "V-depts",
          "name": "职能部门、所属单位",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "V-office",
          "secondName": ""
        },
        {
          "id": "V-tech",
          "name": "公司技术支持队伍",
          "seats": [],
          "attach": "down",
          "duties": "网络与信息系统的建设与运维单位。编制、维护和管理应急预案。承担日常巡检、备份和日志保存。负责应急处置测试并参与演练。事件发生时做应急处置和损害评估，落实基础物资保障，协助灾难恢复，并做应急总结和归档。",
          "parentId": "V-depts",
          "secondName": ""
        }
      ]
    }
  ]
}$cmdorg$::jsonb, true),
    updater = 'V346',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND id = 10
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv,
           jsonb_array_elements(COALESCE(lv->'groups', '[]'::jsonb)) g
      WHERE coalesce(g->>'duties', '') <> ''
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{command_org_template}', $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ],
          "attach": "down",
          "duties": "指挥协调所属单位，配合并参与驻地政府公共卫生事件应急处置。全面领导公司公共卫生突发事件应急管理。提出预案启动和终止建议并报公司应急领导小组决定。对所属单位上报、需要公司决定的处置做出决策。协调指挥所属单位落实驻地政府有关应对。组织现场工作组。落实公司应急领导小组指示。",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "专项应急预案的主管领导"
            },
            {
              "role": "副主任",
              "postName": "机关各部室负责人"
            },
            {
              "role": "成员",
              "postName": "机关各部室相关业务负责人"
            }
          ],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。协助处置Ⅱ级公共卫生突发事件。跟踪研判信息并提出处置意见。督导处置工作，传达公司应急领导小组指示，向有关部门通报。根据指示协调应急专家。完成交办的其他工作。",
          "parentId": "I-special",
          "secondName": ""
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-special",
          "secondName": ""
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "工程管理部门下设应急值班室，负责公司应急值班值守。应急状态下接收公共卫生突发事件信息，第一时间通知质量安全环保部。",
          "parentId": "I-duty",
          "secondName": ""
        },
        {
          "id": "I-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责本专项预案的编制、评估、备案、修订、发布、培训和演练。组织风险辨识、评估和应急资源调查。统筹与所属单位的联络。预警时跟踪处置进展并提供技术支持。应急时组织或参与处置，协调资源，联络卫生行政部门，落实领导小组指示。负责领导小组办公室日常工作。",
          "parentId": "I-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "专项应急预案的主管领导或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公共卫生应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急，协助调动资源。收集并核实现场信息。核实解除应急状态的条件并向领导小组报告。",
          "parentId": "I-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-field",
          "secondName": ""
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成领导小组交办的其他工作。",
          "parentId": "I-duty",
          "secondName": ""
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ],
          "attach": "down",
          "duties": "指挥协调所属单位，配合并参与驻地政府公共卫生事件应急处置。全面领导公司公共卫生突发事件应急管理。提出预案启动和终止建议并报公司应急领导小组决定。对所属单位上报、需要公司决定的处置做出决策。协调指挥所属单位落实驻地政府有关应对。组织现场工作组。落实公司应急领导小组指示。",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "专项应急预案的主管领导"
            },
            {
              "role": "副主任",
              "postName": "机关各部室负责人"
            },
            {
              "role": "成员",
              "postName": "机关各部室相关业务负责人"
            }
          ],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。协助处置Ⅱ级公共卫生突发事件。跟踪研判信息并提出处置意见。督导处置工作，传达公司应急领导小组指示，向有关部门通报。根据指示协调应急专家。完成交办的其他工作。",
          "parentId": "II-special",
          "secondName": ""
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-special",
          "secondName": ""
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "工程管理部门下设应急值班室，负责公司应急值班值守。应急状态下接收公共卫生突发事件信息，第一时间通知质量安全环保部。",
          "parentId": "II-duty",
          "secondName": ""
        },
        {
          "id": "II-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责本专项预案的编制、评估、备案、修订、发布、培训和演练。组织风险辨识、评估和应急资源调查。统筹与所属单位的联络。预警时跟踪处置进展并提供技术支持。应急时组织或参与处置，协调资源，联络卫生行政部门，落实领导小组指示。负责领导小组办公室日常工作。",
          "parentId": "II-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "专项应急预案的主管领导或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公共卫生应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急，协助调动资源。收集并核实现场信息。核实解除应急状态的条件并向领导小组报告。",
          "parentId": "II-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-field",
          "secondName": ""
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成领导小组交办的其他工作。",
          "parentId": "II-duty",
          "secondName": ""
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ],
          "attach": "down",
          "duties": "指挥协调所属单位，配合并参与驻地政府公共卫生事件应急处置。全面领导公司公共卫生突发事件应急管理。提出预案启动和终止建议并报公司应急领导小组决定。对所属单位上报、需要公司决定的处置做出决策。协调指挥所属单位落实驻地政府有关应对。组织现场工作组。落实公司应急领导小组指示。",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "专项应急预案的主管领导"
            },
            {
              "role": "副主任",
              "postName": "机关各部室负责人"
            },
            {
              "role": "成员",
              "postName": "机关各部室相关业务负责人"
            }
          ],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。协助处置Ⅱ级公共卫生突发事件。跟踪研判信息并提出处置意见。督导处置工作，传达公司应急领导小组指示，向有关部门通报。根据指示协调应急专家。完成交办的其他工作。",
          "parentId": "III-special",
          "secondName": ""
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-special",
          "secondName": ""
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "工程管理部门下设应急值班室，负责公司应急值班值守。应急状态下接收公共卫生突发事件信息，第一时间通知质量安全环保部。",
          "parentId": "III-duty",
          "secondName": ""
        },
        {
          "id": "III-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责本专项预案的编制、评估、备案、修订、发布、培训和演练。组织风险辨识、评估和应急资源调查。统筹与所属单位的联络。预警时跟踪处置进展并提供技术支持。应急时组织或参与处置，协调资源，联络卫生行政部门，落实领导小组指示。负责领导小组办公室日常工作。",
          "parentId": "III-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "专项应急预案的主管领导或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公共卫生应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急，协助调动资源。收集并核实现场信息。核实解除应急状态的条件并向领导小组报告。",
          "parentId": "III-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-field",
          "secondName": ""
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成领导小组交办的其他工作。",
          "parentId": "III-duty",
          "secondName": ""
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-special",
          "name": "公司公共卫生突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "业务主管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部负责人"
            }
          ],
          "attach": "down",
          "duties": "指挥协调所属单位，配合并参与驻地政府公共卫生事件应急处置。全面领导公司公共卫生突发事件应急管理。提出预案启动和终止建议并报公司应急领导小组决定。对所属单位上报、需要公司决定的处置做出决策。协调指挥所属单位落实驻地政府有关应对。组织现场工作组。落实公司应急领导小组指示。",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-special-office",
          "name": "公司公共卫生突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "专项应急预案的主管领导"
            },
            {
              "role": "副主任",
              "postName": "机关各部室负责人"
            },
            {
              "role": "成员",
              "postName": "机关各部室相关业务负责人"
            }
          ],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。协助处置Ⅱ级公共卫生突发事件。跟踪研判信息并提出处置意见。督导处置工作，传达公司应急领导小组指示，向有关部门通报。根据指示协调应急专家。完成交办的其他工作。",
          "parentId": "IV-special",
          "secondName": ""
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-special",
          "secondName": ""
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "工程管理部门下设应急值班室，负责公司应急值班值守。应急状态下接收公共卫生突发事件信息，第一时间通知质量安全环保部。",
          "parentId": "IV-duty",
          "secondName": ""
        },
        {
          "id": "IV-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责本专项预案的编制、评估、备案、修订、发布、培训和演练。组织风险辨识、评估和应急资源调查。统筹与所属单位的联络。预警时跟踪处置进展并提供技术支持。应急时组织或参与处置，协调资源，联络卫生行政部门，落实领导小组指示。负责领导小组办公室日常工作。",
          "parentId": "IV-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "专项应急预案的主管领导或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公共卫生应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急，协助调动资源。收集并核实现场信息。核实解除应急状态的条件并向领导小组报告。",
          "parentId": "IV-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-field",
          "secondName": ""
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成领导小组交办的其他工作。",
          "parentId": "IV-duty",
          "secondName": ""
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-duty",
          "secondName": ""
        }
      ]
    }
  ]
}$cmdorg$::jsonb, true),
    updater = 'V346',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND id = 11
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv,
           jsonb_array_elements(COALESCE(lv->'groups', '[]'::jsonb)) g
      WHERE coalesce(g->>'duties', '') <> ''
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{command_org_template}', $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-special",
          "name": "车辆交通突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展应急工作。全面领导公司车辆交通突发事件应急管理。统筹调度应急资源，协调应急专家。审核舆情处置和对外发布信息。提出预案启动和终止建议并报公司应急领导小组决定。组长不能履职时，由组长指定人员或按行政职务高低替补。",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。综合协调处置Ⅱ级车辆交通突发事件。跟踪研判信息并提出处置意见。督导处置，传达领导小组指示，向有关部门通报。统筹调度应急资源，协调应急专家。组织应急期间的值班、综合信息和督办。",
          "parentId": "I-special",
          "secondName": ""
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-special",
          "secondName": ""
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "应急值班室设在工程管理部门，负责公司应急期间值班值守。接收突发事件信息，判断事故类型，向质量安全环保部报告。",
          "parentId": "I-duty",
          "secondName": ""
        },
        {
          "id": "I-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责车辆交通突发事件专项应急预案的编制、评估、备案、修订、发布、培训和演练。开展事故风险辨识、评估和应急资源调查，组织建立应急资源库。组织或指导应急处置，联络应急专家组。应急状态下负责综合信息、应急协调和督办，及时向公司应急领导小组汇报。",
          "parentId": "I-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公司应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急。收集并核实现场信息，保证与公司应急领导小组办公室的联系。核实解除应急状态的条件并报告。",
          "parentId": "I-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-field",
          "secondName": ""
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成公司应急领导小组交办的其他工作。",
          "parentId": "I-duty",
          "secondName": ""
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "由质量安全环保部、党委组织与宣传部（人力资源部、群众工作部）、办公室（党委办公室）等组成。贯彻公司应急领导小组指令。拟定对外发布材料，报组长或分管领导审批后发布。与主要媒体沟通，引导舆论，处置舆论信息，并分析相关法律责任。",
          "parentId": "I-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-special",
          "name": "车辆交通突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展应急工作。全面领导公司车辆交通突发事件应急管理。统筹调度应急资源，协调应急专家。审核舆情处置和对外发布信息。提出预案启动和终止建议并报公司应急领导小组决定。组长不能履职时，由组长指定人员或按行政职务高低替补。",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。综合协调处置Ⅱ级车辆交通突发事件。跟踪研判信息并提出处置意见。督导处置，传达领导小组指示，向有关部门通报。统筹调度应急资源，协调应急专家。组织应急期间的值班、综合信息和督办。",
          "parentId": "II-special",
          "secondName": ""
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-special",
          "secondName": ""
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "应急值班室设在工程管理部门，负责公司应急期间值班值守。接收突发事件信息，判断事故类型，向质量安全环保部报告。",
          "parentId": "II-duty",
          "secondName": ""
        },
        {
          "id": "II-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责车辆交通突发事件专项应急预案的编制、评估、备案、修订、发布、培训和演练。开展事故风险辨识、评估和应急资源调查，组织建立应急资源库。组织或指导应急处置，联络应急专家组。应急状态下负责综合信息、应急协调和督办，及时向公司应急领导小组汇报。",
          "parentId": "II-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公司应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急。收集并核实现场信息，保证与公司应急领导小组办公室的联系。核实解除应急状态的条件并报告。",
          "parentId": "II-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-field",
          "secondName": ""
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成公司应急领导小组交办的其他工作。",
          "parentId": "II-duty",
          "secondName": ""
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "由质量安全环保部、党委组织与宣传部（人力资源部、群众工作部）、办公室（党委办公室）等组成。贯彻公司应急领导小组指令。拟定对外发布材料，报组长或分管领导审批后发布。与主要媒体沟通，引导舆论，处置舆论信息，并分析相关法律责任。",
          "parentId": "II-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-special",
          "name": "车辆交通突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展应急工作。全面领导公司车辆交通突发事件应急管理。统筹调度应急资源，协调应急专家。审核舆情处置和对外发布信息。提出预案启动和终止建议并报公司应急领导小组决定。组长不能履职时，由组长指定人员或按行政职务高低替补。",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。综合协调处置Ⅱ级车辆交通突发事件。跟踪研判信息并提出处置意见。督导处置，传达领导小组指示，向有关部门通报。统筹调度应急资源，协调应急专家。组织应急期间的值班、综合信息和督办。",
          "parentId": "III-special",
          "secondName": ""
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-special",
          "secondName": ""
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "应急值班室设在工程管理部门，负责公司应急期间值班值守。接收突发事件信息，判断事故类型，向质量安全环保部报告。",
          "parentId": "III-duty",
          "secondName": ""
        },
        {
          "id": "III-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责车辆交通突发事件专项应急预案的编制、评估、备案、修订、发布、培训和演练。开展事故风险辨识、评估和应急资源调查，组织建立应急资源库。组织或指导应急处置，联络应急专家组。应急状态下负责综合信息、应急协调和督办，及时向公司应急领导小组汇报。",
          "parentId": "III-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公司应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急。收集并核实现场信息，保证与公司应急领导小组办公室的联系。核实解除应急状态的条件并报告。",
          "parentId": "III-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-field",
          "secondName": ""
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成公司应急领导小组交办的其他工作。",
          "parentId": "III-duty",
          "secondName": ""
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "由质量安全环保部、党委组织与宣传部（人力资源部、群众工作部）、办公室（党委办公室）等组成。贯彻公司应急领导小组指令。拟定对外发布材料，报组长或分管领导审批后发布。与主要媒体沟通，引导舆论，处置舆论信息，并分析相关法律责任。",
          "parentId": "III-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-special",
          "name": "车辆交通突发事件应急领导小组",
          "seats": [
            {
              "role": "组长",
              "postName": "公司分管领导"
            },
            {
              "role": "副组长",
              "postName": "质量安全环保部经理"
            }
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展应急工作。全面领导公司车辆交通突发事件应急管理。统筹调度应急资源，协调应急专家。审核舆情处置和对外发布信息。提出预案启动和终止建议并报公司应急领导小组决定。组长不能履职时，由组长指定人员或按行政职务高低替补。",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-special-office",
          "name": "车辆交通突发事件应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "办公室设在质量安全环保部。综合协调处置Ⅱ级车辆交通突发事件。跟踪研判信息并提出处置意见。督导处置，传达领导小组指示，向有关部门通报。统筹调度应急资源，协调应急专家。组织应急期间的值班、综合信息和督办。",
          "parentId": "IV-special",
          "secondName": ""
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-special",
          "secondName": ""
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "应急值班室设在工程管理部门，负责公司应急期间值班值守。接收突发事件信息，判断事故类型，向质量安全环保部报告。",
          "parentId": "IV-duty",
          "secondName": ""
        },
        {
          "id": "IV-lead",
          "name": "质量安全环保部",
          "seats": [],
          "attach": "down",
          "duties": "负责车辆交通突发事件专项应急预案的编制、评估、备案、修订、发布、培训和演练。开展事故风险辨识、评估和应急资源调查，组织建立应急资源库。组织或指导应急处置，联络应急专家组。应急状态下负责综合信息、应急协调和督办，及时向公司应急领导小组汇报。",
          "parentId": "IV-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由应急领导小组组长指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由公司应急领导小组指令成立。负责现场指挥，指导、督促和协调现场应急。收集并核实现场信息，保证与公司应急领导小组办公室的联系。核实解除应急状态的条件并报告。",
          "parentId": "IV-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-field",
          "secondName": ""
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "应急状态下由相关专家组成，提供技术支持。提出现场应急救援方案的意见，必要时参加现场处置。完成公司应急领导小组交办的其他工作。",
          "parentId": "IV-duty",
          "secondName": ""
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "由质量安全环保部、党委组织与宣传部（人力资源部、群众工作部）、办公室（党委办公室）等组成。贯彻公司应急领导小组指令。拟定对外发布材料，报组长或分管领导审批后发布。与主要媒体沟通，引导舆论，处置舆论信息，并分析相关法律责任。",
          "parentId": "IV-duty",
          "secondName": ""
        }
      ]
    }
  ]
}$cmdorg$::jsonb, true),
    updater = 'V346',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND id = 12
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv,
           jsonb_array_elements(COALESCE(lv->'groups', '[]'::jsonb)) g
      WHERE coalesce(g->>'duties', '') <> ''
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{command_org_template}', $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "I-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "全面落实公司应急领导小组工作部署，指导应急救援体系和制度建设，按事件级别领导应急救援。审定本专项预案。对处置做出决策，或向公司应急领导小组提出建议。根据现场需要指派现场工作组。审定对外发布和上报的事件信息。",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ],
          "attach": "down",
          "duties": "应急领导小组的办事机构。协调应急救援。接收所属单位报告，向集团公司对口办公室和公司领导小组报告并传达指示。持续跟踪事件动态，协调部门和专家参与救援。协调对口部门向公安和地方政府报送信息。完成领导小组交办的其他工作。",
          "parentId": "I-special",
          "secondName": ""
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由其指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由本专项应急领导小组指令成立。协助所属单位现场应急指挥部，指导、督促和协调现场处置，协调应急资源。收集并核实现场信息。核实解除应急状态的条件，向领导小组报告，并向当地政府请示解除。",
          "parentId": "I-office",
          "secondName": ""
        },
        {
          "id": "I-unit",
          "name": "所属单位应急领导小组",
          "seats": [],
          "attach": "down",
          "duties": "所属单位是应对本类突发事件的责任主体，对管辖范围内的突发事件有直接指挥权和处置权。制定本单位预案，落实应对指令。应急结束后完成评估和总结。",
          "parentId": "I-office",
          "secondName": "所属单位现场应急指挥部"
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "II-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "全面落实公司应急领导小组工作部署，指导应急救援体系和制度建设，按事件级别领导应急救援。审定本专项预案。对处置做出决策，或向公司应急领导小组提出建议。根据现场需要指派现场工作组。审定对外发布和上报的事件信息。",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ],
          "attach": "down",
          "duties": "应急领导小组的办事机构。协调应急救援。接收所属单位报告，向集团公司对口办公室和公司领导小组报告并传达指示。持续跟踪事件动态，协调部门和专家参与救援。协调对口部门向公安和地方政府报送信息。完成领导小组交办的其他工作。",
          "parentId": "II-special",
          "secondName": ""
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由其指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由本专项应急领导小组指令成立。协助所属单位现场应急指挥部，指导、督促和协调现场处置，协调应急资源。收集并核实现场信息。核实解除应急状态的条件，向领导小组报告，并向当地政府请示解除。",
          "parentId": "II-office",
          "secondName": ""
        },
        {
          "id": "II-unit",
          "name": "所属单位应急领导小组",
          "seats": [],
          "attach": "down",
          "duties": "所属单位是应对本类突发事件的责任主体，对管辖范围内的突发事件有直接指挥权和处置权。制定本单位预案，落实应对指令。应急结束后完成评估和总结。",
          "parentId": "II-office",
          "secondName": "所属单位现场应急指挥部"
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "III-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "全面落实公司应急领导小组工作部署，指导应急救援体系和制度建设，按事件级别领导应急救援。审定本专项预案。对处置做出决策，或向公司应急领导小组提出建议。根据现场需要指派现场工作组。审定对外发布和上报的事件信息。",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ],
          "attach": "down",
          "duties": "应急领导小组的办事机构。协调应急救援。接收所属单位报告，向集团公司对口办公室和公司领导小组报告并传达指示。持续跟踪事件动态，协调部门和专家参与救援。协调对口部门向公安和地方政府报送信息。完成领导小组交办的其他工作。",
          "parentId": "III-special",
          "secondName": ""
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由其指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由本专项应急领导小组指令成立。协助所属单位现场应急指挥部，指导、督促和协调现场处置，协调应急资源。收集并核实现场信息。核实解除应急状态的条件，向领导小组报告，并向当地政府请示解除。",
          "parentId": "III-office",
          "secondName": ""
        },
        {
          "id": "III-unit",
          "name": "所属单位应急领导小组",
          "seats": [],
          "attach": "down",
          "duties": "所属单位是应对本类突发事件的责任主体，对管辖范围内的突发事件有直接指挥权和处置权。制定本单位预案，落实应对指令。应急结束后完成评估和总结。",
          "parentId": "III-office",
          "secondName": "所属单位现场应急指挥部"
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "IV-special",
          "name": "公共文化场所和文化活动突发事件应急领导小组",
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
          ],
          "attach": "down",
          "duties": "全面落实公司应急领导小组工作部署，指导应急救援体系和制度建设，按事件级别领导应急救援。审定本专项预案。对处置做出决策，或向公司应急领导小组提出建议。根据现场需要指派现场工作组。审定对外发布和上报的事件信息。",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-office",
          "name": "公共文化场所和文化活动突发事件应急领导小组办公室",
          "seats": [
            {
              "role": "组长",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）主要负责人"
            },
            {
              "role": "成员",
              "postName": "党委组织与宣传部（人力资源部、群众工作部）及其他职能部门业务负责人"
            }
          ],
          "attach": "down",
          "duties": "应急领导小组的办事机构。协调应急救援。接收所属单位报告，向集团公司对口办公室和公司领导小组报告并传达指示。持续跟踪事件动态，协调部门和专家参与救援。协调对口部门向公安和地方政府报送信息。完成领导小组交办的其他工作。",
          "parentId": "IV-special",
          "secondName": ""
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "seats": [
            {
              "role": "组长",
              "postName": "本专项应急领导小组组长或由其指定"
            },
            {
              "role": "副组长",
              "postName": "有关人员"
            },
            {
              "role": "成员",
              "postName": "专家"
            }
          ],
          "attach": "down",
          "duties": "不是常设机构。启动Ⅱ级突发事件后，由本专项应急领导小组指令成立。协助所属单位现场应急指挥部，指导、督促和协调现场处置，协调应急资源。收集并核实现场信息。核实解除应急状态的条件，向领导小组报告，并向当地政府请示解除。",
          "parentId": "IV-office",
          "secondName": ""
        },
        {
          "id": "IV-unit",
          "name": "所属单位应急领导小组",
          "seats": [],
          "attach": "down",
          "duties": "所属单位是应对本类突发事件的责任主体，对管辖范围内的突发事件有直接指挥权和处置权。制定本单位预案，落实应对指令。应急结束后完成评估和总结。",
          "parentId": "IV-office",
          "secondName": "所属单位现场应急指挥部"
        }
      ]
    }
  ]
}$cmdorg$::jsonb, true),
    updater = 'V346',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND id = 13
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv,
           jsonb_array_elements(COALESCE(lv->'groups', '[]'::jsonb)) g
      WHERE coalesce(g->>'duties', '') <> ''
  );

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(custom_fields, '{command_org_template}', $cmdorg${
  "levels": [
    {
      "level": "I",
      "groups": [
        {
          "id": "I-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "I-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-special",
          "name": "自然灾害突发事件专项应急领导小组",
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
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展自然灾害突发事件应急工作。落实公司应急领导小组指示。提出预案启动和终止建议，并报公司应急领导小组决定。",
          "parentId": "I-company",
          "secondName": ""
        },
        {
          "id": "I-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ],
          "attach": "right",
          "duties": "协助公司应急领导小组处置Ⅱ级突发事件。跟踪、研判自然灾害突发事件信息，提出处置意见并报应急领导小组决策。督导处置工作，向专项应急领导小组汇报，传达指示。牵头组织预案编制、评估、培训、演练和应急处置。",
          "parentId": "I-special",
          "secondName": ""
        },
        {
          "id": "I-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-special",
          "secondName": ""
        },
        {
          "id": "I-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "I-duty",
          "secondName": ""
        },
        {
          "id": "I-lead",
          "name": "牵头部门",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "I-field",
          "name": "现场工作组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "I-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-field",
          "secondName": ""
        },
        {
          "id": "I-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-duty",
          "secondName": ""
        },
        {
          "id": "I-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "I-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "II",
      "groups": [
        {
          "id": "II-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "II-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-special",
          "name": "自然灾害突发事件专项应急领导小组",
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
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展自然灾害突发事件应急工作。落实公司应急领导小组指示。提出预案启动和终止建议，并报公司应急领导小组决定。",
          "parentId": "II-company",
          "secondName": ""
        },
        {
          "id": "II-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ],
          "attach": "right",
          "duties": "协助公司应急领导小组处置Ⅱ级突发事件。跟踪、研判自然灾害突发事件信息，提出处置意见并报应急领导小组决策。督导处置工作，向专项应急领导小组汇报，传达指示。牵头组织预案编制、评估、培训、演练和应急处置。",
          "parentId": "II-special",
          "secondName": ""
        },
        {
          "id": "II-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-special",
          "secondName": ""
        },
        {
          "id": "II-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "II-duty",
          "secondName": ""
        },
        {
          "id": "II-lead",
          "name": "牵头部门",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "II-field",
          "name": "现场工作组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "II-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-field",
          "secondName": ""
        },
        {
          "id": "II-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-duty",
          "secondName": ""
        },
        {
          "id": "II-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "II-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "III",
      "groups": [
        {
          "id": "III-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "III-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-special",
          "name": "自然灾害突发事件专项应急领导小组",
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
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展自然灾害突发事件应急工作。落实公司应急领导小组指示。提出预案启动和终止建议，并报公司应急领导小组决定。",
          "parentId": "III-company",
          "secondName": ""
        },
        {
          "id": "III-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ],
          "attach": "right",
          "duties": "协助公司应急领导小组处置Ⅱ级突发事件。跟踪、研判自然灾害突发事件信息，提出处置意见并报应急领导小组决策。督导处置工作，向专项应急领导小组汇报，传达指示。牵头组织预案编制、评估、培训、演练和应急处置。",
          "parentId": "III-special",
          "secondName": ""
        },
        {
          "id": "III-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-special",
          "secondName": ""
        },
        {
          "id": "III-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "III-duty",
          "secondName": ""
        },
        {
          "id": "III-lead",
          "name": "牵头部门",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "III-field",
          "name": "现场工作组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "III-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-field",
          "secondName": ""
        },
        {
          "id": "III-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-duty",
          "secondName": ""
        },
        {
          "id": "III-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "III-duty",
          "secondName": ""
        }
      ]
    },
    {
      "level": "IV",
      "groups": [
        {
          "id": "IV-company",
          "name": "公司应急领导小组",
          "seats": [],
          "attach": "",
          "duties": "",
          "parentId": "",
          "secondName": ""
        },
        {
          "id": "IV-company-office",
          "name": "公司应急领导小组办公室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-special",
          "name": "自然灾害突发事件专项应急领导小组",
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
          ],
          "attach": "down",
          "duties": "公司应急领导小组的下设机构，在其领导下开展自然灾害突发事件应急工作。落实公司应急领导小组指示。提出预案启动和终止建议，并报公司应急领导小组决定。",
          "parentId": "IV-company",
          "secondName": ""
        },
        {
          "id": "IV-special-office",
          "name": "自然灾害突发事件专项应急领导小组办公室",
          "seats": [
            {
              "role": "主任",
              "postName": "管道工程部、LNG工程部主要负责人"
            }
          ],
          "attach": "right",
          "duties": "协助公司应急领导小组处置Ⅱ级突发事件。跟踪、研判自然灾害突发事件信息，提出处置意见并报应急领导小组决策。督导处置工作，向专项应急领导小组汇报，传达指示。牵头组织预案编制、评估、培训、演练和应急处置。",
          "parentId": "IV-special",
          "secondName": ""
        },
        {
          "id": "IV-duty",
          "name": "应急值班机构",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-special",
          "secondName": ""
        },
        {
          "id": "IV-duty-room",
          "name": "应急值班室",
          "seats": [],
          "attach": "right",
          "duties": "",
          "parentId": "IV-duty",
          "secondName": ""
        },
        {
          "id": "IV-lead",
          "name": "牵头部门",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-duty",
          "secondName": "机关各部门"
        },
        {
          "id": "IV-field",
          "name": "现场工作组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-duty",
          "secondName": "所属单位应急领导小组"
        },
        {
          "id": "IV-rescue",
          "name": "应急救援队伍",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-field",
          "secondName": ""
        },
        {
          "id": "IV-expert",
          "name": "应急专家组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-duty",
          "secondName": ""
        },
        {
          "id": "IV-news",
          "name": "信息新闻组",
          "seats": [],
          "attach": "down",
          "duties": "",
          "parentId": "IV-duty",
          "secondName": ""
        }
      ]
    }
  ]
}$cmdorg$::jsonb, true),
    updater = 'V346',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND id = 15
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(COALESCE(custom_fields->'command_org_template'->'levels', '[]'::jsonb)) lv,
           jsonb_array_elements(COALESCE(lv->'groups', '[]'::jsonb)) g
      WHERE coalesce(g->>'duties', '') <> ''
  );
