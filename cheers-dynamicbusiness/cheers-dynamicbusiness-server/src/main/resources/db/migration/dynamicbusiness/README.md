# dynamicbusiness · Flyway 迁移

**通用规范**（immutable 已执行版本、三列对齐、DDL/seed 分离、repair 流程）：  
`.cursor/rules/flyway-migration.mdc`

修改本目录 `V*.sql` 前必读通用规范；以下为 **本模块常量** 与当前快照。

## 本模块配置

| 项 | 值 |
|----|-----|
| 迁移目录 | `db/migration/dynamicbusiness/`（本目录） |
| 历史表 | `dynamicbusiness.flyway_schema_history_dynamicbusiness` |
| 应用配置 | `application-local.yaml` → `spring.flyway.*` |
| 数据 seed | `scripts/platform-import/`（**无 DDL**） |
| 管廊租户 seed | `scripts/platform-import/corridor-tenant/`（`CORRIDOR_TENANT_ID` · zone 模型） |
| 本机 repair | `scripts/flyway-repair-local.sh` |

## 当前 classpath 迁移（快照）

| 版本 | 文件 | 职责 |
|------|------|------|
| V1 | `V1__init_dynamicbusiness_schema.sql` | 全量 DDL |
| V2 | `V2__model_field_assignment_codes.sql` | 模型字段 code 幂等键 |
| V8 | `V8__ent_custom_fields_jsonb.sql` | 实体 custom_fields jsonb |
| V9 | `V9__dm_entity_dimension_dedupe.sql` | 去重 dm_entity_dimension 同 scope 有效行 |
| V10 | `V10__base_field_library_field_id.sql` | 基础字段 `library_field_id` 列、历史数据对齐、删除别名表 |
| V11 | `V11__entity_type_base_field_query_rules.sql` | 基础字段可搜索/可筛选/可排序规则列 |
| V12 | `V12__entity_type_group_name.sql` | 数据类型 `group_name` 分组列；历史 `parent_id` 子级迁移为同级分组 |
| V13 | `V13__entity_type_group_registry.sql` | 数据类型分组 seed 到通用 `dynamic_group`（`group_type=ENTITY_TYPE`） |
| V14 | `V14__entity_type_and_model_data_scope.sql` | 数据类型入口字段 + 型号业务域列（初建） |
| V15 | `V15__ent_point_and_route_indexes.sql` | 标准点位表 `ent_point`；`ent_route` 业务编码唯一索引 |
| V16 | `V16__category_user_relation.sql` | 分类-用户关联 |
| V17 | `V17__ent_scene_and_placement.sql` | 三维场景 `ent_scene`、三维摆放 `ent_scene_placement` |
| V18 | `V18__ent_scene_parent_tree_path.sql` | 补齐 `parent_id` / `tree_path`（对齐 EntityDO） |
| V19 | `V19__category_type_category_mode.sql` | 分类种类 `category_mode` |
| V20 | `V20__entity_type_scope_member.sql` | 划分数据成员表 `dynamic_entity_type_scope_member` |
| V21 | `V21__entity_domain.sql` | 入口/型号/实体业务域列统一为 `domain` 并回填存量 |
| V22 | `V22__entity_type_scope_member_ready.sql` | 版本链占位（V20 已直接落 scope_*） |
| V23 | `V23__domain_entry_and_scope_table.sql` | SCOPED→DOMAIN；划分表重命名为 `dynamic_entity_type_scope`；link 表补 `storage_entity_type_code` / `domain` |
| V24 | `V24__entity_category_relation_storage_and_domain.sql` | 分类关联 `entity_type_code` 归一为实际存储类型、补 `domain` 镜像列、去重并建唯一索引 |
| V25 | `V25__drop_generic_dynamic_entity.sql` | 废止 GENERIC：删除空壳通用表 `dynamic_entity`（实体仅 `ent_*`） |
| V26 | `V26__dm_browse_column_rename.sql` | 布局字段对齐：`column_kind` / `category_column` / `model_tab_category` |
| V27 | `V27__dm_model_tab_category_split.sql` | 模型管理左侧分类栏独立表；从布局 MODEL 行迁出并删列 |
| V28 | `V28__dm_data_tab_layout_rename.sql` | `dm_entity_dimension` → `dm_data_tab_layout` |
| V29 | `V29__category_entity_link_entity_type_code.sql` | link 表 `storage_entity_type_code` → `entity_type_code`；索引重命名（合并时自对方原 V26 重编号，避免与布局迁移撞号） |
| V30 | `V30__ent_structure.sql` | 构筑物（structure）专用表 `ent_structure`（`facility_id` 必填，`zone_id` 可选；合并时自对方原 V27 重编号） |
| V31 | `V31__facility_ref_region_column_align.sql` | 设施 `region_id` → `fld_base_facility_ref_region`（对齐字段编码 `FLD-BASE-facility-REF_REGION`） |
| V32 | `V32__category_type_entity_association_mode.sql` | 分类种类 `entity_association_mode`（SINGLE/MULTI）；`region` 默认单归属 |
| V33 | `V33__ent_equipment_id_seq.sql` | 补齐 `ent_equipment.id` 自增序列与 DEFAULT（修创建设备 id 为 null） |
| V34 | `V34__align_ent_and_capability_id_sequences.sql` | 全量校准 `ent_*` 与能力投影相关表的 id 序列（缺 DEFAULT / 序列落后） |
| V35 | `V35__align_ref_base_field_columns.sql` | 废除 REF 捷径列 `zone_id`/`region_id`/`facility_id` → `fld_base_*`（对齐字段编码） |
| V36 | `V36__ent_core_columns_align_entity_do.sql` | 全量 `ent_*` 补齐 `domain` / `tree_path` / `sort`（对齐 EntityDO；修新建类型 query-by-scene 500） |
| V37 | `V37__tenant_physical_isolation.sql` | 实体专用表 + 运行时关联表按租户拆为 `*_t{tenantId}`；基表清空作模板；元数据表名补后缀 |
| V38 | `V38__model_entity_relation.sql` | 型号—实体多对多关联基表 + 按租户拆 `dynamic_model_entity_relation_t{id}` |
| V39 | `V39__dm_model_tab_model_list_props.sql` | 模型管理 Tab 型号列表独立 `model_list_props_id`（与数据 Tab MODEL 列解耦） |
| V40 | `V40__entity_type_model_workbench_mode.sql` | 数据类型 `model_workbench_mode`（MULTI/SINGLE）；`inspection_item` 置为 SINGLE |
| V41 | `V41__drop_equipment_orphan_facility_column.sql` | 删除设备表历史孤儿设施列（若存在） |
| V42 | `V42__ent_code_unique_indexes.sql` | 实体 `code` 租户内唯一索引 |
| V43 | `V43__ent_field_work_standard.sql` | 现场作业标准（SOP）专用表 `ent_field_work_standard`（`version_no` / `publish_status` / `steps_json`）+ 租户分表 |
| V44 | `V44__inspection_sop_relations.sql` | 检查项—SOP、实体—SOP 关联表（租户物理表 `*_t{tenantId}`） |
| V46 | `V46__entity_type_work_scope.sql` | 数据类型 `work_scope`（NETWORK=全网；FACILITY=站场级，默认） |
| V47 | `V47__seed_network_work_scope_samples.sql` | 样例：`region`/`facility` 标 `NETWORK` |
| V48 | `V48__facility_owning_field_and_network_seeds.sql` | `facility_id` 显示名曾写「所属站场」；应急/标准/检查内容等样例标 `NETWORK` |
| V49 | `V49__facility_owning_display_name_changzhan.sql` | 统一 `facility_id` 展示名为「所属场站」（REF→facility 不变） |
| V50 | `V50__inspection_method_instance_refs.sql` | **占位**（原 inspection_method 实例列方案已废弃；清理由 V55 执行） |
| V51 | `V51__dm_five_w_orchestration.sql` | 五维编排 bundle 语义块 + Who 槽位表（与 data-tab-layout 分表） |
| V52 | `V52__inspection_item_pure_standard_library.sql` | 标准检查内容库改回纯库编排（实体层 + 看详情；Who 本类分类+实体） |
| V53 | `V53__inspection_item_native_cascade_layout.sql` | 标准检查内容库普通三 Tab；数据区检查分类宿主+设备分类成员级联；型号关 |
| V54 | `V54__ent_task_execution_step.sql` | 任务执行步骤 `ent_task_execution_step`（租户分表；执行记录表已存在，不在此迁移建） |
| V55 | `V55__retire_inspection_method_legacy.sql` | 删除 `inspection_method` / `method_template_id` 遗留；可选从旧模板迁移至 SOP |
| V56 | `V56__rename_field_work_standard_to_sop.sql` | SOP 真源统一为 `sop`：表 `ent_sop*`、类型/型号改码，软删重复入口 |
| V57 | `V57__dm_five_w_filter_layout.sql` | 分类筛选槽从 Who 布局拆出；`categoryLinkedEntity` 仍保证分类即实体 1:1 |
| V58 | `V58__ent_region_intro_base_field_columns.sql` | 运营区域介绍页 `FLD-BASE-region-*` 补专用表物理列（seed 当时只写了元数据） |
| V59 | `V59__dm_data_tab_layout_scene_and_column_key.sql` | 布局表加 **布局场景（layoutScene）**（`DATA_TAB` / `INSPECTION_PICKER`）；旧行标数据 Tab；无栏分组键的分类行按场景补同一键 |
| V60 | `V60__drop_five_w_orchestration_selection_level.sql` | 删除编排语义块 `selection_level`；开列认布局，What 绑层认 `bindLayer` |
| V61 | `V61__rename_layout_perspective_id_to_tab_id.sql` | 布局行标签页编号：`perspective_id` → `tab_id`（数据 Tab / Who / 筛选槽） |
| V62 | `V62__rename_object_pick_from_and_how_mode.sql` | 槽位 `entity_id_rule` → `object_pick_from`；取值 `LIST_ROW` / `CATEGORY_NODE`；如何栏 `FOLLOW_WHAT` |
| V63 | `V63__orchestration_object_pick_from_on_head.sql` | 编排头加 `object_pick_from`；删除与布局重复的筛选槽/谁槽表 |
| V64 | `V64__dm_data_tab_layout_column_meta.sql` | 布局行扩展 jsonb：`category_column` → **列扩展（column_meta）**（按 column_kind 存各栏扩展，非仅分类） |
| V65 | `V65__dm_data_tab_column_relation.sql` | **栏间关系声明**表：列身份对、关联种类、启用交互等；按数据类型与布局场景分页配置 |
| V66 | `V66__workbench_layout_template_instance.sql` | 工作台布局头（模版/实例）、页面布局引用、栏行改挂 layout_id、类型挂 data_layout_id；废止 layout_scene |
| V67 | `V67__retire_embed_pick_page_key.sql` | 废止过渡 page_key `catalog:*:embed-pick` 与「嵌入勾选·」实例；嵌入改复用目录 dataLayoutId |
| V68 | `V68__seed_inspection_network_work_scope.sql` | 检查项定义及方法目录统一为 `NETWORK`；保留设备、管线检查内容 DOMAIN 入口为 `FACILITY` |
| V69 | `V69__model_governance_columns.sql` | 型号治理状态、本地发起设施、创建用户字段；存量型号定稿为公司规格 |
| V70 | `V70__field_governance_columns.sql` | 字段治理状态、本地发起设施、创建用户字段；存量字段定稿为公司字段 |
| V71 | `V71__workbench_layout_settings_json.sql` | 工作台布局头增加设置 JSON；保存区段配置隐藏状态 |
| V72 | `V72__migrate_layout_cascade_to_column_relations.sql` | layout 旧 `relationMode:cascade`+host/member → 栏间 **CATEGORY_CATEGORY** filter/write；清 `relationRole`、统一 `intersection` |
| V73 | `V73__sop_step_template_entity.sql` | 步骤模板（step template）专用表 `ent_sop_step_template` + 租户分表 |
| V74 | `V74__sop_template_instance_columns.sql` | `ent_sop*` 增 `is_template` / `sop_template_id` / override / `default_*` / `execution_means` |
| V75 | `V75__equipment_inspection_sop_binding.sql` | 设备检查绑定 `dynamic_equipment_inspection_sop_binding`（租户物理表） |
| V76 | `V76__action_entity.sql` | 动作库专用表 `ent_action` + 租户分表 |
| V77 | `V77__action_enablement.sql` | 动作启用表 |
| V78 | `V78__sop_action_tree_columns.sql` | SOP `action_tree_json` 等动作树列 |
| V79 | `V79__drop_sop_step_template.sql` | 删除步骤模板实体 |
| V80 | `V80__sop_method_and_instance_binding.sql` | 通用方法选用/实例绑定表；迁出并 DROP V44/V75 检查专用绑定表 |
| V81 | `V81__layout_sections_instance_data.sql` | 布局头写入区域清单 `filter/who/what`；栏上 `columnSection` 从 FILTER/OBJECT/WHAT 改为区域编号 |
| V82 | `V82__stamp_missing_column_section.sql` | 缺区域编号的栏按创建目录同一规则补写（第 1 块=分类/型号，第 2 块=实体/详情） |
| V83 | `V83__default_what_workface_detail_props.sql` | 「看详情」缺工作面指针时写入默认一块实体详情（已有指针不改） |
| V84 | `V84__entity_type_clear_group_parent.sql` | 清掉误指 `dynamic_group` 的 `parent_id`，补写 `group_name`（应急资源/应急队伍） |
| V85 | `V85__layout_section_arrange.sql` | 区域清单补写摆法 arrange；种子名字等于编号时改为筛选/对象/详情 |
| V86 | `V86__detail_column_follow_edges.sql` | 详情栏补 tabId、迁到第三块并启用；缺则补实体→详情（或分类→详情）筛选线 |
| V87 | `V87__drop_orchestration_what_how_slots.sql` | 编排头删除 what_mode / what_config / how_mode / how_config；只留启用与 object_pick_from |
| V88 | `V88__rename_catalog_orchestration.sql` | `dm_five_w_orchestration` 改名为 `dm_catalog_orchestration` |
| V89 | `V89__selection_source_and_edge_action_only.sql` | 编排头列改为 `selection_source`；关系 `relation_meta` 仅保留 `edgeAction` |
| V90 | `V90__standard_entity_columns.sql` | 规范标准 `ent_standard*` 补业务固定列（编号/级别/发布单位/年份/摘要/出处）；元数据见 `platform-import/standard/` |
| V91 | `V91__host_sop_param_pack.sql` | 设备 `ent_equipment*` 增 `host_sop_param_pack`（宿主 SOP 参数包）；动作 `param_slots_json` 注释改为动作参数定义 |
| V92 | `V92__dynamic_business_plugin_manifest.sql` | 新增动态业务插件清单表 `dynamic_business_plugin_manifest`，后端权威下发插件启停（默认 seed `action-library`） |
| V93 | `V93__detail_follow_edge_action.sql` | 详情跟随线语义独立：历史详情 filter 边迁移为 `edgeAction=detail_follow` |
| V94 | `V94__sop_base_fields_trim_for_editor.sql` | SOP 基础字段收敛：移除实例差量/执行手段/流程种类，动作树仅保留给解析器维护 |
| V95 | `V95__sop_flow_graph_json.sql` | SOP 增 `flow_graph_json` 流程图展示字段（只读预览先行） |
| V96 | `V96__sop_retire_template_base_fields.sql` | SOP 基础字段去模板化：隐藏/移除模板实例语义字段，保留解析器路径 |
| V97 | `V97__sop_standard_pdf_url.sql` | SOP 增 `standard_pdf_url`，支持标准 PDF 预览与下载 |
| V99 | `V99__sop_migrate_steps_json_to_action_tree.sql` | 退役 steps_json 元数据；旧步骤 JSON（`_deprecated_steps_json`/`steps_json`）迁入 `action_tree_json`（缺动作则按标题建 `act-mig-*`） |
| V98 | `V98__sop_cleanup_retired_field_assignments.sql` | 清理 SOP 历史模板字段分配；`deleted=true` 基础字段统一禁用，避免继续进入 CRUD 投影 |
| V100 | `V100__trim_inspection_item_create_fields.sql` | 检查项新建表单收敛：下线执行统计字段分配（`FLD-INS-004/008/009`） |
| V107 | `V107__rename_inspection_content_registry_code.sql` | 保留检查项管理目录注册码 `inspection-content`，统一分类/型号/实体为检查项口径并清理旧「检查内容」标签 |
| V108 | `V108__cleanup_orphan_column_relations.sql` | 清理栏间关系历史孤儿边（端点不在当前布局身份集合），避免图上不可见但保存报端点错误 |
| V109 | `V109__rename_sop_binding_to_relation_target.sql` | 通用绑定去 SOP 语义：方法/宿主绑定表重命名为 relation，列改为 `target_type`/`target_id`，并迁移存量值 |
| V110 | `V110__dynamic_business_orchestration.sql` | 动态业务编排能力主迁移（流程与编排结构） |
| V113 | `V113__sop_step_tree_json_unify.sql` | SOP 步骤字段权威切到 `step_tree_json`，存量从 `action_tree_json` 回填并切换模型字段分配 |
| V114 | `V114__inspection_step_tree_field_enable.sql` | 检查项补齐 `step_tree_json` 字段库/基础字段/型号分配，退役 `action_tree_json` 分配 |
| V115 | `V115__fix_inspection_step_field_path.sql` | 检查项步骤字段落层修复（历史已执行并经 repair，对外以 V116 做统一收敛） |
| V116 | `V116__repair_inspection_step_tree_base_path.sql` | V115 后增量纠偏：恢复检查项步骤字段到“基础字段 + 物理列 + BASE 分配”统一路径 |
| V117 | `V117__repair_inspection_flow_graph_base_path.sql` | 检查项流程图字段统一收敛到“基础字段 + 物理列 + BASE 分配”路径 |
| V118 | `V118__protocol_legacy_field_names_retire.sql` | 协议解析旧字段命名一次性退役，只保留新命名（command/translation/signal-mapping/sample-messages） |
| V119 | `V119__repair_data_protocol_catalog_bootstrap.sql` | 修复 data_protocol 目录 bootstrap 缺口（分类类型、编排头、布局绑定） |
| V121 | `V121__data_protocol_protocol_matrix_and_index_fields.sql` | data_protocol 全网作用域 + 多协议模型矩阵 + 检索字段标准化分配 |
| V122 | `V122__ent_data_protocol_tenant_tables.sql` | 按租户隔离规则创建 `ent_data_protocol` 模板表与 `ent_data_protocol_t{tenantId}` 物理表，并回写目录表名 |
| V123 | `V123__rename_standard_source_ref_to_attachments.sql` | 规范标准附件列从 `source_ref` 改名为 `attachments`（字段编码=物理列名），清 CRUD 缓存 |
| V124 | `V124__dissolve_title_after_field_groups.sql` | 去掉型号分组名「标题后」魔术；字段回未分组，标题后改由详情栏配置勾选 |
| V125 | `V125__official_structured_semantics_and_step_tree_hang.sql` | 结构化列正式用途收口；`type_config` 收成 jsonb；已知目录写下步骤树挂载；登记步骤树/协议解析插件 |
| V126 | `V126__action_execution_means_hidden_jsonb.sql` | 动作适用手段恢复为隐藏基础字段；`execution_means` 列改为 jsonb，从 custom_fields 收口 |
| V127 | `V127__ent_data_protocol_command_direction.sql` | 数据协议「方向」升成类型基础字段；`ent_data_protocol` / `ent_data_protocol_t*` 补 `command_direction`，从 custom_fields 收口 |
| V128 | `V128__ent_equipment_protocol_versions.sql` | 设备台账 `protocol_versions` jsonb 数组；执行取第一种。元数据见 `dynamic_equipment_protocol_versions.sql` |
| V129 | `V129__layout_tab_id_stable_prefix.sql` | 布局页编号收口为 `tab-*`；边上栏身份跟着改名，不删边 |
| V130 | `V130__step_tree_pack_hang.sql` | 检查项步骤树挂载改为 `step_tree_pack`，并写下人/无人机/机器人/摄像机的 packMethods |
| V131 | `V131__condition_strategy.sql` | 条件策略主表；平台预置「采集结果到了就往执行账里记一条过程」 |
| V132 | `V132__condition_strategy_inspection.sql` | 巡检开跑三连与采集后更新账/步的平台预置策略 |
| V133 | `V133__ent_equipment_platform_protocol.sql` | 设备台账 `platform_protocol` 单值列；当前使用的平台对接协议。元数据见 `dynamic_equipment_protocol_versions.sql` |
| V134 | `V134__ent_equipment_execution_means.sql` | 设备台账 `execution_means` 多选 jsonb 列；对齐 seed 15 的 equipment BASE 字段 |
| V135 | `V135__patrol_task_draft_orchestration_keys.sql` | 总任务草稿袋编排键：`scheduleEnabled`/`arrangePreview*` → `orchestrationCommitted`/`orchestrationPreview*` |
| V136 | `V136__ent_anomaly.sql` | 异常记录专用表 `ent_anomaly`；巡检异常型号与样例行从任务执行记录挪到这本账 |
| V137 | `V137__device_collection_anomaly_model.sql` | 异常记录上的型号「设备采集异常」，所属设备引用由采集写入 |
| V138 | `V138__action_duration_store_seconds.sql` | 动作耗时数字按秒存；已按分写下的默认值换成整数秒 |
| V139 | `V139__action_duration_keep_display_unit.sql` | 动作耗时已是秒；没选过单位的参数把显示单位记为分 |
| V140 | `V140__ent_equipment_dji_cloud_access.sql` | 设备台账补大疆上云接入方式、网关序列号、飞机序列号。设备行见 `dynamic_equipment_dji_cloud.sql` |
| V141 | `V141__ent_data_protocol_version_and_communication.sql` | 数据协议「协议版本」「通讯方式」升成类型基础字段物理列 |
| V142 | `V142__model_auto_param_defaults.sql` | 设备型号增加自动模式 `auto_param_defaults` |
| V143 | `V143__equipment_protocol_fields_on_drone_models.sql` | 设备默认协议、支持的协议改为机场、飞机、东古无人机、机器人的型号扩展字段，并去掉设备表上的这两列 |
| V144 | `V144__equipment_payload_mounts.sql` | 飞机、机场、东古无人机、机器人增加挂载点扩展字段；摄像机型号去掉负载位置，已填的编号收到上级的挂载点 |
| V145 | `V145__model_model_relation.sql` | 模型—模型多对多先建同类型、异类型两张租户表 |
| V146 | `V146__model_model_relation_one_table.sql` | 把这两张表收成一张，用来源类型和目标类型区分同类型、异类型 |
| V147 | `V147__equipment_model_relation_fields.sql` | 摄像机型号分配适用机型，无人机型号分配可挂载设备类型；值在型号关联表 |
| V148 | `V148__equipment_means_and_cloud_fields_on_models.sql` | 设备适用手段和大疆上云字段归入对应设备型号 |
| V149 | `V149__equipment_check_param_base_field.sql` | 设备检查参数收口为设备类型基础字段 |
| V150 | `V150__rename_execution_means_to_execution_mode.sql` | 动作侧执行方式字段改名并收敛词表说明 |
| V151 | `V151__equipment_check_means_base_field.sql` | 检查方式回到设备类型基础字段 |
| V152 | `V152__model_field_assignment_alias.sql` | 型号字段分配增加显示别名 |
| V153 | `V153__intelligent_analysis_and_action_authority.sql` | 建立智能分析能力、服务接入、分析任务及动作类型投影 |
| V154 | `V154__bind_verified_analysis_capability.sql` | 只绑定经资料确认的存量智能分析动作 |
| V155 | `V155__action_models_and_groups.sql` | 动作目录改为五种模型；迁移动作组成员；协议配置退出动作库 |
> **版本号说明**：本仓库已登记至 **V155**。若本地另有未入库的脚本，不得在本节写成已登记版本；补齐或占用空号须另任务提交后再更新本节。


> **跨机合并说明**：本机布局迁移已占用 V26–V28 且已执行；对方原 `V26__category_*` / `V27__ent_structure` 在合并后改为 V29/V30。若对方库已按旧文件名执行过 V26/V27，需对齐历史表 `version`/`script` 后 `flyway:repair`，再拉本分支。
已停用脚本在 `db/backup/flyway-legacy-pre-seed/`，不得放回本目录。

> 上表随发版更新；改版本链时同步更新本节，并遵守通用规范中的历史对齐流程。

## 部署路径

**空库**

1. 启动 `dynamicbusiness-server` → Flyway 顺序执行 classpath 中全部 `V*.sql`
2. `scripts/platform-import/import-dev-all.sh`（仅 seed）

**已有库**（改过迁移文件名/SQL、或跑过 `regenerate-v1-from-db.py`）

1. 按通用规范对齐历史表 `version` / `script`
2. `./scripts/flyway-repair-local.sh`（若仓库未提供该脚本，对本模块执行 `mvn flyway:repair` 并指定与 `application-local.yaml` 一致的 locations / 历史表）
3. 重启服务验证

### V72（layout cascade → 栏间关系）发布检查

**顺序**：先让 Flyway 在本环境执行 **V72**，再部署已移除 seed legacy 的前端。

1. 启动 `dynamicbusiness-server`（或对本 schema 跑 migrate），确认历史表出现 version **72**、script `V72__migrate_layout_cascade_to_column_relations.sql`、success = true。
2. 验收（期望查询 1～3 均为 **0 行**）：

```bash
# 推荐：含 Flyway 72 检查 + 数据验收
./Sinopec-SpringCloud/scripts/verify-v72-cascade-to-column-relations.sh

# 其它库/环境（测试、预发）：
PGHOST=… PGPORT=5432 PGUSER=… PGPASSWORD=… PGDATABASE=… \
  ./Sinopec-SpringCloud/scripts/verify-v72-cascade-to-column-relations.sh

# 仅 SQL（不含 Flyway 检查）：
PGPASSWORD=… psql -h … -U postgres -d sinopec \
  -f Sinopec-SpringCloud/scripts/verify-v72-cascade-to-column-relations.sql
```

3. 本机 dev（2026-08-27）：V72 已登记；验收 1～3 均为 0 行；layout 14/15/16 已写入 filter/write 边（layout 16 的 filter 边为迁移前已有，V72 补 write）。

若跳过 V72 就发前端：仍带 `relationMode:cascade` 的旧布局会在选用分类里回显成「两栏独立交集」，filter from/to 丢失——须先跑迁移再发版。

## 查看历史

```bash
PGPASSWORD=Coolhomer psql -h 127.0.0.1 -U postgres -d sinopec -c \
  "SELECT installed_rank, version, script, checksum, success
   FROM dynamicbusiness.flyway_schema_history_dynamicbusiness
   ORDER BY installed_rank;"
```

## 与 platform-import 分工

| 层 | 位置 | 内容 |
|----|------|------|
| DDL | 本目录 Flyway | 建表 / 改表 |
| 元数据 seed | `scripts/platform-import/` | 实体类型、字段、模型、门户等；`system/import.sh` 结束时会执行 `evict_category_tree_cache.sh` 清理分类树 Redis 缓存 |
| 导出 | `scripts/export-platform-import.py` | 只写 seed，不写 DDL |

## 变更记录

| 日期 | 说明 |
|------|------|
| 2026-11-27 | V312–V319：证件/外协与作业管理页面；业务操作表与报修/工单/告警/作业许可操作种子；告警人工 close；平台字段编码；本机已 repair 登记 |
| 2026-11-27 | V319：告警人工关闭 close（与 signal_close 分开）；本机已 psql 执行 + history 登记 + repair |
| 2026-11-27 | V320：`dynamic_operation_role_grant` 按业务操作授权；页面 maintain 种子；本机已 psql 执行 + history 登记 + repair（ignoreMigrationPatterns `*:missing`） |
| 2026-11-27 | V321：巡检任务 `task` 管理状态与执行账 `task_record_patrol`/`task_excution_record` 执行状态业务操作种子 |
| 2026-11-27 | V322：告警 `mark_handling`（未处理/处理中→处理中）；本机已 psql + history + repair |
| 2026-11-27 | V324：告警分类 `analysis`（智能分析）给已有 `alarm_root` 的租户；本机已 psql + history + repair |
| 2026-11-27 | V323：应急事件 `emergency` 业务操作种子（接报/研判/启动/变级/结案/步骤/上报）；本机已 psql + history + repair |
| 2026-11-27 | V325：共用形状 `patrol_execution`；作业许可 `start_approval` + 批准通知动作；应急启动 `copy_command_org_from_plan`；本机已 psql + history + repair |
| 2026-11-24 | V304：构筑物专用表增加坐标列 `fld_loc_014`，挂上字段库「坐标」，不回填位置 |
| 2026-11-03 | V194：联动执行方式选项改成自动执行、人工确认后执行，可空 |
| 2026-11-03 | V193：事件主题「告警或消除」打开可筛选，告警联动点选时只列出告警和告警消除 |
| 2026-11-03 | V192：事件主题「字段说明」列改成「主题内容」 |
| 2026-11-03 | V191：事件主题「支持阶段」改成「告警或消除」，选项改成告警、告警消除。告警规则上的成立事件、恢复事件改成告警事件、告警消除事件 |
| 2026-11-03 | V190：各租户打开事件主题字段说明插件，详情按内容表展示，不再只剩 JSON 原文 |
| 2026-11-03 | V189：事件主题「字段说明」列改成事件载荷说明用途，不再挂协议字段说明 |
| 2026-10-31 | V183：详情栏名称仍是「区段C栏」或「区段栏」时，改成所属类型中文名。手改过的名称不动 |
| 2026-10-11 | V155：动作目录按五种标准模型迁移；正式动作组成员替代复合布尔；动作侧协议角色退出运行时 |
| 2026-09-18 | V134：设备台账补 `execution_means` jsonb 列，对齐 seed 15 的 BASE 字段，避免查储罐/设备报系统异常 |
| 2026-09-18 | V132：巡检开跑三连与采集后更新账/步的平台预置策略 |
| 2026-09-17 | V131：条件策略主表；平台预置「采集结果到了就往执行账里记一条过程」 |
| 2026-09-16 | V129：布局页编号收口为稳定 `tab-*`；类型写在这一页布局行；边上栏身份跟着改名，不删边 |
| 2026-09-14 | V125：结构化用途收口；`type_config` 收成 jsonb；步骤树挂载写入目录配置；登记步骤树/协议解析插件 |
| 2026-09-14 | V124：溶解型号分组名「标题后」；标题后字段改由该数据目录详情栏配置勾选 |
| 2026-09-14 | V123：规范标准附件列 `source_ref` → `attachments`（字段库/基础字段/分配/台账列/列映射），不再把引用出处当附件 |
| 2026-09-13 | V122：按租户物理隔离创建 `ent_data_protocol` 模板表与各租户 `ent_data_protocol_t{id}`，元数据改写带后缀真表名 |
| 2026-09-13 | V121：data_protocol 升级为全网作用域（NETWORK），并预置 WS/MQTT/HTTP/OPC/Modbus/BACnet/IEC/DNP3 协议模型矩阵与可检索字段分配 |
| 2026-09-13 | V119：修复 data_protocol 目录创建链路缺口，补齐分类类型、编排头、data_layout 绑定，避免数据管理空白工作区 |
| 2026-09-13 | V118：协议解析能力旧字段命名退役（`protocol_schema_json` 等），统一只保留新命名字段链路 |
| 2026-09-13 | V117：修复 inspection_item 的 flow_graph_json 路径，统一回基础字段 + 物理列 + BASE 分配，消除流程图字段未分配报错 |
| 2026-09-13 | V116：在 V115 已执行且 repair 后做前向纠偏，统一 inspection_item 步骤字段为基础字段主路径（补物理列、恢复基础字段、分配改回 BASE） |
| 2026-09-13 | V115：修复 inspection_item 的 step_tree_json 落层，补实体物理列并统一回基础字段路径，消除 query-by-scene 列不存在错误 |
| 2026-09-13 | V114：检查项补齐 `step_tree_json`（字段库、基础字段、型号分配），并退役 `action_tree_json` 分配 |
| 2026-09-13 | V113：SOP 步骤字段权威改为 `step_tree_json`，回填历史 `action_tree_json`，并切换 `dynamic_entity_type_base_field` / `dynamic_model_field_assignment` 到新字段 |
| 2026-09-10 | V109：通用绑定模型去 SOP 语义，方法/宿主绑定表改名为 relation，并统一为 `target_type`/`target_id` |
| 2026-09-10 | V108：清理 `dm_data_tab_column_relation` 历史孤儿边（from/to 任一端点不在当前布局身份集合），消除关系图不可见边导致的保存报错 |
| 2026-09-10 | V107：保留 `inspection-content` 目录注册码；统一底座 `inspection_item` 的分类/型号/实体显示口径（检查分类/检查项），并回填检查项管理布局历史「检查内容」标签 |
| 2026-09-09 | V106：`dm_data_tab_column_relation.relation_meta` 历史键名从 `linkKeys` 迁移到 `refFieldCodes`，并清理旧键 |
| 2026-09-07 | V100：检查项新建表单收敛，下线执行统计字段分配（FLD-INS-004/008/009） |
| 2026-09-07 | V99：退役 steps_json；将 `_deprecated_steps_json`/`steps_json` 迁入 `action_tree_json`（同标题共用迁移动作） |
| 2026-09-07 | V98：清理 SOP 模型字段中的历史模板字段；归一 `dynamic_entity_type_base_field` 中 `deleted=true` 行为禁用状态 |
| 2026-09-07 | V97：SOP 增 standard_pdf_url 字段，提供标准 PDF 预览/下载入口 |
| 2026-09-07 | V96：SOP 基础字段去模板化，移除 is_template/sop_template_id 等模板实例字段展示 |
| 2026-09-07 | V95：SOP 增 flow_graph_json（流程图展示字段），步骤权威仍为 action_tree_json |
| 2026-09-07 | V94：SOP 基础字段收敛，隐藏动作树原始 JSON，移除实例差量/执行手段/流程种类基础字段 |
| 2026-09-07 | V93：详情跟随语义独立为 `detail_follow`，迁移历史详情 filter 边 |
| 2026-09-07 | V92：新增动态业务插件清单表（后端权威插件启停），默认注入 `action-library` |
| 2026-09-05 | V84：清掉数据类型 `parent_id` 误指 `dynamic_group` 的行，补写 `group_name`（应急资源/应急队伍） |
| 2026-08-29 | V76–V80：动作库、动作启用、SOP 动作树列、删步骤模板、通用 SOP 方法/实例绑定（迁出检查专用表） |
| 2026-08-27 | V73–V75：步骤模板表、SOP 模板/实例列、设备检查绑定表；seed 见 `scripts/platform-import/sop/10–13` |
| 2026-08-27 | V72：layout `relationMode:cascade`+host/member → 栏间 **CATEGORY_CATEGORY** filter/write；验收 `scripts/verify-v72-cascade-to-column-relations.sql`；本机 dev 已 migrate + 验收通过 |
| 2026-08-26 | V71：工作台布局头增加 `settings_json`，持久化 FILTER、OBJECT、WHAT 区段配置隐藏状态 |
| 2026-08-26 | V70：字段增加治理状态、本地发起设施、创建用户字段；存量字段定稿为 `COMPANY` |
| 2026-09-06 | V91：设备表增宿主 SOP 参数包列 `host_sop_param_pack`；动作 `param_slots_json` 语义改为动作参数定义 |
| 2026-08-26 | V69：型号增加治理状态、本地发起设施、创建用户字段；存量型号定稿为 `COMPANY` |
| 2026-08-26 | V68：检查项定义及方法相关目录统一为 `NETWORK`；不修改设备、管线检查内容 DOMAIN 入口 |
| 2026-08-15 | V60：删除 `dm_five_w_orchestration.selection_level`；开列认布局，What 绑层认 `bindLayer` |
| 2026-08-14 | V58：运营区域介绍页基础字段补 `ent_region` / `ent_region_t*` 物理列，并从 `custom_fields` 回填 |
| 2026-08-02 | V46：数据类型 `work_scope`（NETWORK/FACILITY）；API 字段 `workScope`，空默认 FACILITY，非法值 400 |
| 2026-08-02 | V47：样例全网目录 `region`/`facility` 写入 `work_scope=NETWORK` |
| 2026-07-29 | V36：`ent_*` 补齐 `domain`/`tree_path`/`sort`；同步修正运行时建表模板（修 standard 等新建类型 query-by-scene 500） |
| 2026-07-29 | V34：全量校准 `ent_*` / `model_crud_form_definition` / `business_capability` / `capability_component_projection` id 序列 |
| 2026-07-29 | V33：`ent_equipment` 补 `ent_equipment_id_seq` 与 id DEFAULT（对齐其它 ent_*） |
| 2026-07-28 | V28：`dm_entity_dimension` → `dm_data_tab_layout`；弃用 dimension 表述 |
| 2026-07-28 | V27：`dm_model_tab_category` 独立表；布局表删除 `model_tab_category` |
| 2026-07-28 | V26：浏览布局字段重命名对齐前端 |
| 2026-07-26 | V25：删除空壳 `dynamic_entity`；实体访问仅 `ent_*` + EntityRepository |
| 2026-07-26 | V24：分类关联只存实际存储类型（`task_patrol`→`task`）、新增 `domain` 镜像列、按「租户+存储类型+实体+分类」去重建唯一索引 |
| 2026-07-26 | V23：入口 SCOPED→DOMAIN；`dynamic_entity_type_scope_member`→`dynamic_entity_type_scope`；分类 link 存储类型列 |
| 2026-07-22 | V18：`ent_scene`/`ent_scene_placement` 补 `parent_id`、`tree_path`（修 query-by-scene 500） |
| 2026-07-22 | V17：`ent_scene` / `ent_scene_placement`（三维按动态业务收编阶段 1） |
| 2026-07-14 | V15：`ent_point` 标准点位表；`ent_route` code 唯一索引（巡检域 SCOPED 复用存储） |
| 2026-07-13 | V14：数据类型 `entry_kind` / `base_entity_type_code` / `data_scope`；模型 `data_scope` |
| 2026-07-13 | platform-import：`system/import.sh` 结束后清理分类树 Redis 缓存，避免 seed 后仍返回仅根节点的旧树 |
| 2026-07-13 | V13：数据类型分组复用通用 `dynamic_group`（`group_type=ENTITY_TYPE`），不再单独建表 |
| 2026-07-13 | V12：数据类型 `group_name` 分组列；历史 `parent_id` 子级迁移为同级分组 |
| 2026-07-13 | V10：基础字段 `library_field_id` 标准关联，删除 `base_field_library_name_alias` |
| 2026-07-08 | 迁移整理为 V1–V3；通用规则迁至 `flyway-migration.mdc` |
