-- 后期处置改成树。每个小节是一步，小节里的事项是它下面的子步骤。
-- 只改这一列里已经写入的七份预案。不改预警步骤，也不改应急响应步骤。

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET aftermath_step_tree_json = $json$[
  {
    "order": 1,
    "nodeKey": "after-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "损失统计、总结汇报和恢复重建"
  },
  {
    "order": 1,
    "nodeKey": "after-1-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "应急处置工作结束后，相关信息化支持队伍做好网络与信息系统安全突发事件中损失情况的统计、汇总。"
  },
  {
    "order": 2,
    "nodeKey": "after-1-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "对任务完成情况进行总结和汇报。"
  },
  {
    "order": 3,
    "nodeKey": "after-1-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "不断改进网络与信息系统安全突发事件的应急保障工作。"
  },
  {
    "order": 4,
    "nodeKey": "after-1-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "开展恢复与重建工作。"
  },
  {
    "order": 2,
    "nodeKey": "after-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "（1）风险评估"
  },
  {
    "order": 1,
    "nodeKey": "after-2-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "应急响应结束后，对发生网络安全事件的网络或信息系统进行风险评估，形成评估报告。"
  },
  {
    "order": 2,
    "nodeKey": "after-2-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "及时发现可能存在的安全隐患和安全风险。"
  },
  {
    "order": 3,
    "nodeKey": "after-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "（2）预案修改和维护"
  },
  {
    "order": 1,
    "nodeKey": "after-3-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "根据应急过程中暴露的问题和调查评估结果，对预案进行相应的修改和维护。"
  },
  {
    "order": 4,
    "nodeKey": "after-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "（3）分级总结与归档"
  },
  {
    "order": 1,
    "nodeKey": "after-4-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "对于Ⅰ、Ⅱ、Ⅲ级事件，相关信息化支持队伍负责对现场应急情况进行总结，由总部相关职能部门进行归档。"
  },
  {
    "order": 2,
    "nodeKey": "after-4-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "对于Ⅰ级、Ⅱ级事件，按《国家管网集团网络与信息系统安全突发事件专项应急预案》要求执行。"
  },
  {
    "order": 3,
    "nodeKey": "after-4-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "对于Ⅲ级事件，将总结上报总部相关职能部门，并抄送集团公司网络与信息系统安全突发事件应急领导小组办公室备案。"
  },
  {
    "order": 4,
    "nodeKey": "after-4-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "对于Ⅳ、Ⅴ级事件，相关信息化支持队伍负责对现场应急情况进行总结，由公司网络与信息系统主管部门进行归档，并报公司网络与信息系统安全突发事件应急领导小组办公室备案。"
  }
]$json$::jsonb,
    updater = 'V414',
    update_time = CURRENT_TIMESTAMP
WHERE id = 10
  AND deleted = false
  AND name LIKE '%网络及信息系统%';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET aftermath_step_tree_json = $json$[
  {
    "order": 1,
    "nodeKey": "after-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "7.1 损害评估"
  },
  {
    "order": 1,
    "nodeKey": "after-1-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "公共卫生突发事件应急响应终止后，公司质量安全环保部组织事发单位或者配合地方政府开展公共卫生突发事件损害评估。"
  },
  {
    "order": 2,
    "nodeKey": "after-1-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "评估结论作为公共卫生突发事件调查处理、损害赔偿的依据。"
  },
  {
    "order": 2,
    "nodeKey": "after-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "7.2 善后处置"
  },
  {
    "order": 1,
    "nodeKey": "after-2-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "在应急领导小组统一领导下，由公司质量安全环保部牵头，相关部门配合、事发单位负责做好受影响人员的补助、抚慰、抚恤和赔偿工作，确保社会稳定。"
  },
  {
    "order": 2,
    "nodeKey": "after-2-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "必要情况下，成立善后工作机构。"
  },
  {
    "order": 3,
    "nodeKey": "after-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "7.3 评估总结"
  },
  {
    "order": 1,
    "nodeKey": "after-3-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "应急处置结束后，由公司质量安全环保部牵头，相关部门配合、事发单位负责对公共卫生突发事件造成的损失进行统计、核实和上报。"
  },
  {
    "order": 2,
    "nodeKey": "after-3-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "做好公共卫生突发事件应急处置相关资料的收集、整理和归档工作。"
  },
  {
    "order": 3,
    "nodeKey": "after-3-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "依据应急处置过程记录、现场各专业应急救援队伍的总结报告、现场工作小组掌握的应急情况、应急救援行动的实际效果及产生的社会影响和公众反应，由所属单位组织开展应急处置工作评估，并编写评估总结报告。"
  },
  {
    "order": 4,
    "nodeKey": "after-3-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "跟踪落实改进事宜。"
  },
  {
    "order": 5,
    "nodeKey": "after-3-5",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "根据需要由公司质量安全环保部修订公司公共卫生突发事件应急预案，持续完善公共卫生突发事件应急管理体系。"
  },
  {
    "order": 4,
    "nodeKey": "after-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "7.4 事件调查"
  },
  {
    "order": 1,
    "nodeKey": "after-4-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "公共卫生突发事件应急响应终止后，根据国家法律法规要求，成立公共卫生突发事件调查组。"
  },
  {
    "order": 2,
    "nodeKey": "after-4-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "及时对公共卫生突发事件原因、性质、责任等问题进行调查。"
  },
  {
    "order": 3,
    "nodeKey": "after-4-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "编写调查报告，制定预防改进措施。"
  },
  {
    "order": 5,
    "nodeKey": "after-5",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "7.5 保险理赔"
  },
  {
    "order": 1,
    "nodeKey": "after-5-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-5",
    "stepDescription": "公共卫生突发事件发生后，各级财务部门负责督促保险机构及时开展保险受理、赔付工作，将损失情况及时向保险监管部门和保险机构通报，协助做好保险理赔和纠纷处理工作。"
  },
  {
    "order": 2,
    "nodeKey": "after-5-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-5",
    "stepDescription": "所属单位要为本单位应急救援人员购买人身意外伤害保险，减少应急救援人员的人身风险。"
  }
]$json$::jsonb,
    updater = 'V414',
    update_time = CURRENT_TIMESTAMP
WHERE id = 11
  AND deleted = false
  AND name LIKE '%公共卫生%';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET aftermath_step_tree_json = $json$[
  {
    "order": 1,
    "nodeKey": "after-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "响应终止后的善后"
  },
  {
    "order": 1,
    "nodeKey": "after-1-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "本预案应急响应终止后，相关部门、事发单位应积极配合公安交警部门查清事故原因。"
  },
  {
    "order": 2,
    "nodeKey": "after-1-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "做好受伤人员的抢救、人员安置、家属接待安抚和善后工作。"
  },
  {
    "order": 3,
    "nodeKey": "after-1-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "组织开展事故原因内部调查，配合地方政府组织的事故调查。"
  },
  {
    "order": 4,
    "nodeKey": "after-1-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "根据事故调查结论，制定预防改进措施，对应急响应和处理情况进行总结评估。"
  },
  {
    "order": 5,
    "nodeKey": "after-1-5",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "总结评估报告上报驻地政府的同时，上报公司专项应急领导小组办公室，并对预案进一步修订。"
  },
  {
    "order": 2,
    "nodeKey": "after-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "8.1 恢复与善后"
  },
  {
    "order": 1,
    "nodeKey": "after-2-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "在应急领导小组统一领导下，由质量安全环保部牵头，相关部门配合、事发单位负责突发事件善后处置工作，及时制订恢复计划和善后处理措施，并组织实施。"
  },
  {
    "order": 2,
    "nodeKey": "after-2-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "必要情况下，成立善后工作机构。"
  },
  {
    "order": 3,
    "nodeKey": "after-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "8.2 总结与评估"
  },
  {
    "order": 1,
    "nodeKey": "after-3-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "应急处置结束后，由质量安全环保部牵头，相关部门配合、事发单位负责对突发事件造成的损失进行统计、核实和上报。"
  },
  {
    "order": 2,
    "nodeKey": "after-3-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "组织开展突发事件应对工作总结评估，形成总结评估报告。"
  },
  {
    "order": 4,
    "nodeKey": "after-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "8.3 事故调查"
  },
  {
    "order": 1,
    "nodeKey": "after-4-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "突发事件发生后，由质量安全环保部牵头，根据国家法律法规和集团公司要求，组建突发事件调查组，按规定程序及时组织开展突发事件调查。"
  },
  {
    "order": 5,
    "nodeKey": "after-5",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "8.4 保险理赔"
  },
  {
    "order": 1,
    "nodeKey": "after-5-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-5",
    "stepDescription": "突发事件发生后，公司及所属单位财务部门负责督促保险机构及时开展保险受理、赔付工作，将损失情况及时向保险监管部门和保险机构通报，协助做好保险理赔和纠纷处理工作。"
  },
  {
    "order": 2,
    "nodeKey": "after-5-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-5",
    "stepDescription": "所属单位及参建单位要为本单位应急救援人员购买人身意外伤害保险，减少应急救援人员的人身风险。"
  }
]$json$::jsonb,
    updater = 'V414',
    update_time = CURRENT_TIMESTAMP
WHERE id = 12
  AND deleted = false
  AND name LIKE '%车辆交通%';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET aftermath_step_tree_json = $json$[
  {
    "order": 1,
    "nodeKey": "after-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "4.6 后期处理"
  },
  {
    "order": 1,
    "nodeKey": "after-1-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "各有关部门和单位组织开展突发事件中受伤人员的医疗救治。"
  },
  {
    "order": 2,
    "nodeKey": "after-1-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "做好死亡人员的善后处理。"
  },
  {
    "order": 3,
    "nodeKey": "after-1-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "安抚有关人员，做好稳定工作。"
  },
  {
    "order": 4,
    "nodeKey": "after-1-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "对事件及时总结，提出改进和完善的有关措施。"
  }
]$json$::jsonb,
    updater = 'V414',
    update_time = CURRENT_TIMESTAMP
WHERE id = 13
  AND deleted = false
  AND name LIKE '%公共文化%';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET aftermath_step_tree_json = $json$[
  {
    "order": 1,
    "nodeKey": "after-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "4.1 恢复与重建"
  },
  {
    "order": 1,
    "nodeKey": "after-1-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "在应急领导小组统一领导下，管道工程部、LNG工程部牵头，相关部门配合，事发单位负责生产安全事故善后处置工作，及时制订恢复重建计划和善后处理措施并组织实施。"
  },
  {
    "order": 2,
    "nodeKey": "after-1-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "必要情况下，成立善后工作机构。"
  },
  {
    "order": 2,
    "nodeKey": "after-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "4.2 总结与评估"
  },
  {
    "order": 1,
    "nodeKey": "after-2-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "应急处置结束后，由管道工程部、LNG工程部牵头，相关部门配合、事发单位负责对事故造成的损失进行统计、核实和上报。"
  },
  {
    "order": 2,
    "nodeKey": "after-2-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "组织开展事故应对工作总结评估，形成总结评估报告。"
  },
  {
    "order": 3,
    "nodeKey": "after-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "4.3 事故调查"
  },
  {
    "order": 1,
    "nodeKey": "after-3-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "突发事件发生后，由质量安全环保处牵头，根据国家法律法规和集团公司要求，组建突发事件调查组，按规定程序及时组织开展突发事件调查。"
  },
  {
    "order": 4,
    "nodeKey": "after-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "4.4 保险理赔"
  },
  {
    "order": 1,
    "nodeKey": "after-4-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "突发事件发生后，事发单位财务部门负责督促保险机构及时开展保险受理、赔付工作，将损失情况及时向保险监管部门和保险机构通报，协助做好保险理赔和纠纷处理工作。"
  },
  {
    "order": 2,
    "nodeKey": "after-4-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "所属企业要为本单位应急救援人员购买人身意外伤害保险，减少应急救援人员的人身风险。"
  }
]$json$::jsonb,
    updater = 'V414',
    update_time = CURRENT_TIMESTAMP
WHERE id = 14
  AND deleted = false
  AND name LIKE '%生产安全%';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET aftermath_step_tree_json = $json$[
  {
    "order": 1,
    "nodeKey": "after-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "响应终止后继续开展的工作"
  },
  {
    "order": 1,
    "nodeKey": "after-1-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "本预案应急响应终止后，事发单位应按照本单位自然灾害突发事件继续开展相关工作。"
  },
  {
    "order": 2,
    "nodeKey": "after-1-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "按照地方政府要求，组织进行环境的恢复。"
  },
  {
    "order": 3,
    "nodeKey": "after-1-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "组织进行抢险过程评估和应急救援能力评估。"
  },
  {
    "order": 4,
    "nodeKey": "after-1-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "组织进行预案的修订。"
  },
  {
    "order": 2,
    "nodeKey": "after-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "6.1 恢复与重建"
  },
  {
    "order": 1,
    "nodeKey": "after-2-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "在应急响应基本结束后，公司及所属单位要尽快开展灾害损失评估和生产安全评估工作，对不符合安全生产要求的设施进行更新或修缮。"
  },
  {
    "order": 2,
    "nodeKey": "after-2-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "公司负责对所属单位恢复正常生产和生活秩序进行检查和验收，严格把关。"
  },
  {
    "order": 3,
    "nodeKey": "after-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "6.2 总结、评估和改进"
  },
  {
    "order": 1,
    "nodeKey": "after-3-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "应急救灾工作结束后，由所属单位、公司应急领导小组组织编制抢险救灾总结报告，分别报送公司、集团公司自然灾害突发事件应急领导小组办公室备案。"
  },
  {
    "order": 2,
    "nodeKey": "after-3-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-3",
    "stepDescription": "针对自然灾害突发事件的应对情况开展后评估，对应急响应的所有步骤和措施与本预案进行对照，根据发现的问题及时对预案进行修订完善，或改进应急管理工作。"
  },
  {
    "order": 4,
    "nodeKey": "after-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "6.3 事故调查"
  },
  {
    "order": 1,
    "nodeKey": "after-4-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-4",
    "stepDescription": "突发事件发生后，应由质量安全环保部牵头，根据国家法律法规要求，组建突发事件调查组，及时组织开展或配合集团公司、政府部门进行突发事件调查处理及责任追究工作。"
  },
  {
    "order": 5,
    "nodeKey": "after-5",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "6.4 保险理赔"
  },
  {
    "order": 1,
    "nodeKey": "after-5-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-5",
    "stepDescription": "突发事件发生后，事发单位财务部门负责督促保险机构及时开展保险受理、赔付工作，将损失情况及时向保险监管部门和保险机构通报，协助做好保险理赔和纠纷处理工作。"
  },
  {
    "order": 2,
    "nodeKey": "after-5-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-5",
    "stepDescription": "所属企业要为本单位应急救援人员购买人身意外伤害保险，减少应急救援人员的人身风险。"
  }
]$json$::jsonb,
    updater = 'V414',
    update_time = CURRENT_TIMESTAMP
WHERE id = 15
  AND deleted = false
  AND name LIKE '%自然灾害%';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET aftermath_step_tree_json = $json$[
  {
    "order": 1,
    "nodeKey": "after-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "4.4.1 后期工作"
  },
  {
    "order": 1,
    "nodeKey": "after-1-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "群体性事件经过现场处置，聚集人员等被劝返回后，各单位要认真做好思想稳定和矛盾化解工作。"
  },
  {
    "order": 2,
    "nodeKey": "after-1-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "对因不了解有关规定而存在的误解，要说明真相，深入细致做好思想工作，坚决避免违背承诺、失信而重新引发群体性事件。"
  },
  {
    "order": 3,
    "nodeKey": "after-1-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "依法维护信访秩序。对应急事件中的违法犯罪行为，由公安机关依法处理。"
  },
  {
    "order": 4,
    "nodeKey": "after-1-4",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "对无理缠访闹访、违法聚集滋事而受到处理的行为要向社会曝光。"
  },
  {
    "order": 5,
    "nodeKey": "after-1-5",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "对上级领导有批示的群体性事件，承办单位应严格按照《信访工作条例》规定的程序和时效办结，并及时将处理结果呈报上级领导。"
  },
  {
    "order": 6,
    "nodeKey": "after-1-6",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-1",
    "stepDescription": "对处理结果有批示的，要进一步做好贯彻落实。"
  },
  {
    "order": 2,
    "nodeKey": "after-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": null,
    "stepDescription": "4.4.2 总结与改进"
  },
  {
    "order": 1,
    "nodeKey": "after-2-1",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "事发责任单位应及时总结群体性事件应急处置工作的经验教训。"
  },
  {
    "order": 2,
    "nodeKey": "after-2-2",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "进一步完善本单位预案，改进预案操作执行中存在的不足。"
  },
  {
    "order": 3,
    "nodeKey": "after-2-3",
    "actionId": "",
    "paramSlots": [],
    "parentNodeKey": "after-2",
    "stepDescription": "不断加强应急管理工作。"
  }
]$json$::jsonb,
    updater = 'V414',
    update_time = CURRENT_TIMESTAMP
WHERE id = 16
  AND deleted = false
  AND name LIKE '%群体性%';
