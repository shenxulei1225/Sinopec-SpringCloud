-- 现场处置单独一列，不分等级。
-- 只写回四份已有预案：车辆交通第七章第一时间救援、公共文化第五章三个救援方案、
-- 自然灾害附件 2 推荐处置技术、生产安全 3.4 那一句。
-- 各级响应里重复的处置句删掉或改成只留报告、升级。不改预警步骤，不改后期处置步骤，不改管廊。
ALTER TABLE dynamicbusiness.ent_emergentcy_plan_t1
    ADD COLUMN IF NOT EXISTS onsite_step_tree_json jsonb;
ALTER TABLE dynamicbusiness.ent_emergentcy_plan_t123
    ADD COLUMN IF NOT EXISTS onsite_step_tree_json jsonb;

INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, sort_order, status,
    creator, create_time, updater, update_time, deleted, tenant_id,
    is_searchable, is_filterable, is_sortable
)
SELECT entity_type_code, 'onsite_step_tree_json', '现场处置步骤', data_type, false, 960, status,
       'V484', CURRENT_TIMESTAMP, 'V484', CURRENT_TIMESTAMP, false, tenant_id,
       is_searchable, is_filterable, is_sortable
FROM dynamicbusiness.dynamic_entity_type_base_field src
WHERE src.deleted = false
  AND src.field_code = 'warning_step_tree_json'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field existing
      WHERE existing.deleted = false
        AND existing.tenant_id = src.tenant_id
        AND existing.entity_type_code = src.entity_type_code
        AND existing.field_code = 'onsite_step_tree_json'
  );

CREATE OR REPLACE FUNCTION dynamicbusiness.v484_rewrite_response_steps(tree jsonb, drops text[], rewrites jsonb)
RETURNS jsonb
LANGUAGE plpgsql
AS $$
DECLARE
    methods jsonb := '[]'::jsonb;
    method jsonb;
    kept jsonb;
    node jsonb;
    key text;
BEGIN
    IF tree IS NULL OR jsonb_typeof(tree) <> 'object' THEN
        RETURN tree;
    END IF;
    FOR method IN SELECT value FROM jsonb_array_elements(COALESCE(tree->'methods', '[]'::jsonb))
    LOOP
        kept := '[]'::jsonb;
        FOR node IN SELECT value FROM jsonb_array_elements(COALESCE(method->'stepTree', '[]'::jsonb))
        LOOP
            key := node->>'nodeKey';
            IF key = ANY(drops) THEN
                CONTINUE;
            END IF;
            IF rewrites ? key THEN
                node := jsonb_set(node, '{stepDescription}', to_jsonb(rewrites->>key));
            END IF;
            kept := kept || jsonb_build_array(node);
        END LOOP;
        method := jsonb_set(method, '{stepTree}', kept);
        methods := methods || jsonb_build_array(method);
    END LOOP;
    RETURN jsonb_set(tree, '{methods}', methods);
END;
$$;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET onsite_step_tree_json = $json$[
  {"order": 1, "nodeKey": "onsite-1", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "所属单位按照应急预案迅速处置，控制影响，防止次生。"}
]$json$,
    step_tree_json = dynamicbusiness.v484_rewrite_response_steps(
        step_tree_json,
        ARRAY['i-5', 'iv-1'],
        '{"iii-5":"无法控制时请求扩大应急。","ii-7":"事发单位1小时内向当地安全生产监督部门报告。"}'::jsonb
    )
WHERE deleted = false
  AND name = '生产安全事故综合应急预案';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET onsite_step_tree_json = $json$[
  {"order": 1, "nodeKey": "onsite-1", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "事故发生后，同车人员先撤到安全区域，设置警示标志，开启应急灯。"},
  {"order": 2, "nodeKey": "onsite-2", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "车上人员全部被困且尚未完全丧失行为能力时，拨打消防和交通报警电话，并开展自救。"},
  {"order": 3, "nodeKey": "onsite-3", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "部分人员被困时，未被困人员先设置警示标志防止次生事故，再拨打救援电话，在确保自身安全的情况下救援。"},
  {"order": 4, "nodeKey": "onsite-4", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "地方救援到达前保护现场，并寻求周围人员帮助。"},
  {"order": 5, "nodeKey": "onsite-5", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "车辆坠河时，车内人员用车上现有工具破窗自救。"},
  {"order": 6, "nodeKey": "onsite-6", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "事发单位根据现场情况，请求公司或当地政府支援。"},
  {"order": 7, "nodeKey": "onsite-7", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "交警到达后，协助划定警戒区域，配合交通管制，禁止无关车辆进入，保证救援道路畅通。"},
  {"order": 8, "nodeKey": "onsite-8", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "公司应急领导小组组织协调有关部门和单位参与处理。"}
]$json$,
    step_tree_json = dynamicbusiness.v484_rewrite_response_steps(
        step_tree_json,
        ARRAY['iii-1', 'iii-2', 'ii-1', 'ii-2', 'ii-6', 'iv-1', 'iv-2', 'iv-3', 'i-1', 'i-2', 'i-3'],
        '{"iv-4":"社会影响需要公司协调时再请求启动公司响应。"}'::jsonb
    )
WHERE deleted = false
  AND name = '车辆交通突发事件专项应急预案';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET onsite_step_tree_json = $json$[
  {"order": 1, "nodeKey": "onsite-fire", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "火灾、爆炸或建筑物坍塌"},
  {"order": 2, "nodeKey": "onsite-fire-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "隔离疏散，并对周围交通管制，设置难民安置点和治安警戒。"},
  {"order": 3, "nodeKey": "onsite-fire-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "医疗救护组抢救或送医，并做好消毒。"},
  {"order": 4, "nodeKey": "onsite-fire-3", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "专家组制定抢险方案。"},
  {"order": 5, "nodeKey": "onsite-fire-4", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "消防灭火、抢救伤员，并建立洗消站。"},
  {"order": 6, "nodeKey": "onsite-fire-5", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "工程抢险组实施抢险。"},
  {"order": 7, "nodeKey": "onsite-fire-6", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "有爆炸或倒塌预兆时，现场人员立即撤离。"},
  {"order": 8, "nodeKey": "onsite-fire-7", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "用扩音设备宣传防护和逃生。"},
  {"order": 9, "nodeKey": "onsite-fire-8", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fire", "stepDescription": "力量不足时向当地政府求援，并配合救援。"},
  {"order": 10, "nodeKey": "onsite-stamp", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "踩踏"},
  {"order": 11, "nodeKey": "onsite-stamp-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-stamp", "stepDescription": "设置疏散通道并警戒。"},
  {"order": 12, "nodeKey": "onsite-stamp-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-stamp", "stepDescription": "配合公安、武警、消防抢救被踩踏人员。"},
  {"order": 13, "nodeKey": "onsite-stamp-3", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-stamp", "stepDescription": "抢救或送医。"},
  {"order": 14, "nodeKey": "onsite-stamp-4", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-stamp", "stepDescription": "用扩音设备宣传疏散。"},
  {"order": 15, "nodeKey": "onsite-stamp-5", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-stamp", "stepDescription": "配合当地政府和现场指挥部。"},
  {"order": 16, "nodeKey": "onsite-terror", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "恐怖袭击"},
  {"order": 17, "nodeKey": "onsite-terror-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-terror", "stepDescription": "及时报警，与地方政府联系，按政府反恐预案配合。"}
]$json$,
    step_tree_json = dynamicbusiness.v484_rewrite_response_steps(
        step_tree_json,
        ARRAY['ii-7', 'iii-5', 'i-4', 'iv-3'],
        '{"iv-1":"判断社会影响是否需要上报。"}'::jsonb
    )
WHERE deleted = false
  AND name = '公共文化场所及文化活动突发事件专项应急预案';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET onsite_step_tree_json = $json$[
  {"order": 1, "nodeKey": "onsite-short", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "水毁：管道短距离悬空、露管或埋深不足"},
  {"order": 2, "nodeKey": "onsite-short-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-short", "stepDescription": "冲沟回填，恢复地貌。"},
  {"order": 3, "nodeKey": "onsite-short-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-short", "stepDescription": "组织设计单位现场勘查。需要时增加二次水工保护。"},
  {"order": 4, "nodeKey": "onsite-float", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "水毁：管道出现漂管"},
  {"order": 5, "nodeKey": "onsite-float-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-float", "stepDescription": "组织监理、施工、设计单位现场核实漂管区域，重新制定方案并增加稳管设计。"},
  {"order": 6, "nodeKey": "onsite-float-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-float", "stepDescription": "按现场实际增加水工保护。"},
  {"order": 7, "nodeKey": "onsite-float-3", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-float", "stepDescription": "管道稳管、临时压覆。"},
  {"order": 8, "nodeKey": "onsite-float-4", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-float", "stepDescription": "按现场设置临时管道牵引。应力较大时组织施工单位换新管，释放焊缝应力。"},
  {"order": 9, "nodeKey": "onsite-long", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "水毁：管道长距离悬空"},
  {"order": 10, "nodeKey": "onsite-long-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-long", "stepDescription": "周边设临时截排水，特别是悬空两端，防止冲刷加长悬空。"},
  {"order": 11, "nodeKey": "onsite-long-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-long", "stepDescription": "悬空两端冲沟边坡防渗。降雨或无法截排时覆盖防渗材料，防止冲刷和滑塌。"},
  {"order": 12, "nodeKey": "onsite-long-3", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-long", "stepDescription": "用枕木、袋装土等垒砌支撑，防止管道下垂。"},
  {"order": 13, "nodeKey": "onsite-sink", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "地质灾害：采空区塌陷、岩溶塌陷、冻土融沉导致的差异沉降或悬空"},
  {"order": 14, "nodeKey": "onsite-sink-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-sink", "stepDescription": "组织设计单位勘察并出方案，施工单位按方案重新填埋。"},
  {"order": 15, "nodeKey": "onsite-sink-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-sink", "stepDescription": "周边设临时截排水，防止汇水进入塌陷区。"},
  {"order": 16, "nodeKey": "onsite-sink-3", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-sink", "stepDescription": "对悬空处人工回填并压实。"},
  {"order": 17, "nodeKey": "onsite-slide", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "地质灾害：滑坡"},
  {"order": 18, "nodeKey": "onsite-slide-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-slide", "stepDescription": "现场勘测。管线应力较大时断管释放焊缝应力，断管两侧开挖并按焊接工艺连头。"},
  {"order": 19, "nodeKey": "onsite-slide-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-slide", "stepDescription": "夯填后缘拉张裂缝，防止地表水灌入。"},
  {"order": 20, "nodeKey": "onsite-slide-3", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-slide", "stepDescription": "滑坡周边特别是后缘设截排水，防止汇水进入滑坡体。"},
  {"order": 21, "nodeKey": "onsite-slide-4", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-slide", "stepDescription": "正在降雨或无法截排时，在滑坡体表面防渗。"},
  {"order": 22, "nodeKey": "onsite-rock", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "洪水：危岩崩塌"},
  {"order": 23, "nodeKey": "onsite-rock-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-rock", "stepDescription": "在确保安全的前提下，在管道上方堆填袋装土、挖落石槽。"},
  {"order": 24, "nodeKey": "onsite-fall", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "洪水：管线落石"},
  {"order": 25, "nodeKey": "onsite-fall-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fall", "stepDescription": "施工机组对石方段管沟排查。卵粒石层、强风化岩石层适当加大管沟坡度。"},
  {"order": 26, "nodeKey": "onsite-fall-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-fall", "stepDescription": "必要时清除落石，并按需要检查管道变形。"},
  {"order": 27, "nodeKey": "onsite-flood", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "洪水：长距离淹没管道"},
  {"order": 28, "nodeKey": "onsite-flood-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-flood", "stepDescription": "监控冲刷部位的埋深、外露和漂管。有漂管时按漂管处置方案处置。"},
  {"order": 29, "nodeKey": "onsite-dam", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "洪水：上游溃坝将要影响穿越管道"},
  {"order": 30, "nodeKey": "onsite-dam-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-dam", "stepDescription": "监测水库水位，并加强巡检。"},
  {"order": 31, "nodeKey": "onsite-dam-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-dam", "stepDescription": "管道稳管、临时压覆。"},
  {"order": 32, "nodeKey": "onsite-hydro-local", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "水工损坏：水工局部损坏"},
  {"order": 33, "nodeKey": "onsite-hydro-local-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-hydro-local", "stepDescription": "对水工临时修复。"},
  {"order": 34, "nodeKey": "onsite-hydro-lost", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "水工损坏：水工丧失保护功能"},
  {"order": 35, "nodeKey": "onsite-hydro-lost-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-hydro-lost", "stepDescription": "采取临时防护，保护管道。"},
  {"order": 36, "nodeKey": "onsite-manual", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "站场阀室：手动阀室进水"},
  {"order": 37, "nodeKey": "onsite-manual-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-manual", "stepDescription": "安排人员监控水位。"},
  {"order": 38, "nodeKey": "onsite-manual-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-manual", "stepDescription": "在阀室周围开挖排水沟，将水引出阀室。"},
  {"order": 39, "nodeKey": "onsite-rtu", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "站场阀室：RTU阀室进水"},
  {"order": 40, "nodeKey": "onsite-rtu-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-rtu", "stepDescription": "将阀室电器元件提前拆除，并对原件接口做好密封。"},
  {"order": 41, "nodeKey": "onsite-rtu-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-rtu", "stepDescription": "阀室周边设围堰或排水沟，并排出阀室内的水。"},
  {"order": 42, "nodeKey": "onsite-settle", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "站场阀室：阀室地面沉降"},
  {"order": 43, "nodeKey": "onsite-settle-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-settle", "stepDescription": "检查工艺管道是否受力。受力变形则重新安装。"},
  {"order": 44, "nodeKey": "onsite-settle-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-settle", "stepDescription": "对沉降回填夯实并恢复。"},
  {"order": 45, "nodeKey": "onsite-quake", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "地震：管道线路及附近土体整体性和连续性遭到破坏"},
  {"order": 46, "nodeKey": "onsite-quake-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-quake", "stepDescription": "组织施工承包商现场勘察，查看管线受损情况并做安全性评估。"},
  {"order": 47, "nodeKey": "onsite-quake-2", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-quake", "stepDescription": "排查震后管线变形和焊缝质量。变形和焊口开裂的部位割除后重新焊接。"},
  {"order": 48, "nodeKey": "onsite-secondary", "actionId": "", "paramSlots": [], "parentNodeKey": null, "stepDescription": "次生灾害：爆炸、着火、环境污染、油气泄漏或管体变形"},
  {"order": 49, "nodeKey": "onsite-secondary-1", "actionId": "", "paramSlots": [], "parentNodeKey": "onsite-secondary", "stepDescription": "按相关预案处置。"}
]$json$,
    step_tree_json = dynamicbusiness.v484_rewrite_response_steps(
        step_tree_json,
        ARRAY['iii-4', 'iv-1', 'iv-2', 'i-5'],
        '{"iii-3":"牵头部门核实现场信息，决定是否派人支援。","ii-4":"Ⅱ级时现场工作组赶赴现场协调指挥。","ii-6":"事发单位1小时内向当地政府报告。","iv-3":"判断是否需要上报公司。未达到公司启动条件时，不启动公司响应。"}'::jsonb
    )
WHERE deleted = false
  AND name = '自然灾害突发事件专项应急预案';

DROP FUNCTION dynamicbusiness.v484_rewrite_response_steps(jsonb, text[], jsonb);
