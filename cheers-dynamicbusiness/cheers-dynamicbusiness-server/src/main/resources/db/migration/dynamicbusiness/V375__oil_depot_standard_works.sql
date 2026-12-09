-- 按已核对的石化作业补标准作业库。一条是一项能单独派下去的作业。
-- 许可只记在这项作业上，不写进每一个小步。
-- 进罐、清罐引用受限空间。卸油、管输、水路、加剂和罐外操作不引用。
-- 关系写入租户自己的关联表。基表上已有的许可关系抄进租户表，页面才读得到。

CREATE OR REPLACE FUNCTION dynamicbusiness.v375_group(p_key text, p_order int, p_title text)
RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key, 'order', p_order, 'actionId', '', 'paramSlots', '[]'::jsonb,
        'nodeType', 'GROUP', 'required', true,
        'stepDescription', p_title, 'detailDescription', p_title
    );
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v375_step(
    p_key text, p_order int, p_parent text,
    p_action text, p_acceptance text,
    p_hazard text, p_consequence text, p_control text,
    p_stop text, p_evidence text
) RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key, 'order', p_order, 'parentNodeKey', p_parent,
        'actionId', '', 'paramSlots', '[]'::jsonb,
        'nodeType', 'STEP', 'required', true,
        'stepDescription', p_action || '。合格：' || p_acceptance,
        'acceptance', p_acceptance,
        'hazard', p_hazard, 'consequence', p_consequence, 'control', p_control,
        'stopCondition', p_stop, 'evidence', p_evidence,
        'permitRequired', false,
        'detailDescription', concat_ws(E'\n',
            '动作：' || p_action, '合格：' || p_acceptance,
            '危险：' || p_hazard, '后果：' || p_consequence, '控制：' || p_control,
            '停工：' || p_stop, '留下：' || p_evidence
        )
    );
$$;

DO $$
DECLARE
    rec record;
    spec record;
    v_root_id bigint;
    v_model_id bigint;
    v_cat_id bigint;
    v_work_id bigint;
    v_permit_id bigint;
    v_table text;
    v_permit_table text;
    v_link text;
    v_rel text;
    v_model_link text;
    v_steps jsonb;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        v_permit_table := 'ent_permit_type_t' || rec.tenant_id::text;
        v_link := 'dynamic_category_entity_link_t' || rec.tenant_id::text;
        v_rel := 'dynamic_entity_relation_t' || rec.tenant_id::text;
        v_model_link := 'dynamic_model_category_relation_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;

        SELECT id INTO v_root_id FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work_root' AND deleted = false
        ORDER BY id LIMIT 1;
        SELECT id INTO v_model_id FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-standard-work' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_root_id IS NULL OR v_model_id IS NULL THEN
            CONTINUE;
        END IF;

        SELECT id INTO v_cat_id FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'sw-cat-transfer' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_cat_id IS NULL THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                v_root_id, '收发油', 'sw-cat-transfer', 'standard_work', 2, 6, 1, '收发油',
                'V375', 'V375', false, rec.tenant_id, 'standard_work_root'
            ) RETURNING id INTO v_cat_id;
        END IF;
        UPDATE dynamicbusiness.dynamic_category
        SET name = '收发油', parent_id = v_root_id, level = 2, sort = 6,
            tree_path = '/' || v_root_id::text || '/' || v_cat_id::text || '/',
            update_time = CURRENT_TIMESTAMP
        WHERE id = v_cat_id;

        INSERT INTO dynamicbusiness.dynamic_model_category_relation (
            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
            model_code, category_code
        )
        SELECT v_model_id, v_cat_id, 'standard_work', 6, 'V375', 'V375', false, rec.tenant_id,
               'MODEL-standard-work', 'sw-cat-transfer'
        WHERE NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
            WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
              AND own.model_code = 'MODEL-standard-work' AND own.category_code = 'sw-cat-transfer'
        );
        IF to_regclass('dynamicbusiness.' || v_model_link) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code)
                SELECT %s, %s, 'standard_work', 6, 'V375', 'V375', false, %s,
                       'MODEL-standard-work', 'sw-cat-transfer'
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.model_code = 'MODEL-standard-work'
                      AND own.category_code = 'sw-cat-transfer'
                )
            $c$, v_model_link, v_model_id, v_cat_id, rec.tenant_id, v_model_link);
        END IF;

        IF to_regclass('dynamicbusiness.' || v_rel) IS NOT NULL
           AND to_regclass('dynamicbusiness.dynamic_entity_relation') IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    source_entity_id, target_entity_id, relation_type, field_code,
                    source_model_code, target_model_code,
                    source_entity_type_code, target_entity_type_code,
                    creator, updater, deleted, tenant_id, status)
                SELECT src.source_entity_id, src.target_entity_id, src.relation_type, src.field_code,
                       src.source_model_code, src.target_model_code,
                       src.source_entity_type_code, src.target_entity_type_code,
                       'V375', 'V375', false, src.tenant_id, COALESCE(src.status, 1)
                FROM dynamicbusiness.dynamic_entity_relation src
                WHERE src.deleted = false AND src.tenant_id = %s AND src.field_code = 'permit_type_ids'
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.deleted = false AND own.field_code = 'permit_type_ids'
                        AND own.source_entity_id = src.source_entity_id
                        AND own.target_entity_id = src.target_entity_id
                  )
            $c$, v_rel, rec.tenant_id, v_rel);
        END IF;

        FOR spec IN
            SELECT * FROM (VALUES
                ('standard-work-unload', '卸油作业', '公路接卸。先确认天气和场地，再连接鹤管，按交底流速卸入指定油罐。', 'sw-cat-transfer', NULL, 20),
                ('standard-work-pipeline-download', '管输下载作业', '按下载流程把管道来油收进指定油罐，监看压力和液位。', 'sw-cat-transfer', NULL, 21),
                ('standard-work-waterway', '水路收发油', '船岸连接后按交底流速收油或发油，结束后断开软管。', 'sw-cat-transfer', NULL, 22),
                ('standard-work-gas-unload', '卸气作业', '接卸液化气或氢。接口匹配后再卸，结束后确认无泄漏。', 'sw-cat-transfer', NULL, 23),
                ('standard-work-inbound-check', '入库检查', '按到货单据核对数量和包装，不合格的隔离。', 'sw-cat-transfer', NULL, 24),
                ('standard-work-dosing', '加剂作业', '核对剂种和加入量后加入，留下批号和加入量。', 'sw-cat-transfer', NULL, 25),
                ('standard-work-tank-drain', '油罐脱水', '在罐外从脱水口放水，见到油就关闭。', 'sw-cat-transfer', NULL, 26),
                ('standard-work-tank-gauge', '油罐计量', '在计量口量油高和水高，不进入罐内。', 'sw-cat-transfer', NULL, 27),
                ('standard-work-tank-sample', '油罐采样', '在采样口取样、封样、贴标签，不进入罐内。', 'sw-cat-transfer', NULL, 28),
                ('standard-work-tank-entry', '油罐进罐检查', '受限空间许可批准且气体合格后，进罐查看内壁和附件。', 'sw-cat-confined', 'permit-type-confined', 29),
                ('standard-work-tank-clean', '油罐清罐', '受限空间许可批准后，清出罐内残油和沉积物。', 'sw-cat-confined', 'permit-type-confined', 30)
            ) AS t(code, name, content, category_code, permit_code, sort_no)
        LOOP
            v_steps := CASE spec.code
                WHEN 'standard-work-unload' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('u1', 2, 'prep', '确认天气和环境符合接卸条件', '无雷雨、大风，场地无明火',
                        '雷雨或附近有明火仍接卸', '着火', '天气或场地不满足就停止接卸', '天气不适合就停', '环境确认'),
                    dynamicbusiness.v375_step('u2', 3, 'prep', '核对油品、数量和接收油罐空容', '品种一致，空容够本次来油',
                        '卸错罐或冒罐', '混油或溢油', '品种或空容不对就不得连接鹤管', '对不上就停', '油品和空容核对'),
                    dynamicbusiness.v375_step('u3', 4, 'prep', '接好静电接地和防溢', '接地导通，防溢可用',
                        '未接地就卸油', '静电引燃', '接地和防溢未好不得开阀', '未导通就停', '接地确认'),
                    dynamicbusiness.v375_group('do', 5, '操作步骤'),
                    dynamicbusiness.v375_step('u4', 6, 'do', '连接鹤管并按交底流速卸油', '流速不超过交底',
                        '流速过快', '静电或冒罐', '超过交底流速就关小阀门', '流速超限就停', '流速和开始时间'),
                    dynamicbusiness.v375_step('u5', 7, 'do', '监看接收罐液位', '液位不超过安全高度',
                        '液位超高仍继续', '溢油', '接近安全高度就减速，到了就停', '到达安全高度就停', '液位记录'),
                    dynamicbusiness.v375_group('after', 8, '操作后检查'),
                    dynamicbusiness.v375_step('u6', 9, 'after', '排空鹤管，关闭阀门，断开接地', '鹤管无残油，阀门关闭，接地已拆',
                        '带油断开', '地面污染', '先排空再断开', '未排空不得断开', '结束时间'),
                    dynamicbusiness.v375_step('u7', 10, 'after', '确认地面无渗漏并收好工器具', '无渗漏，工器具已清点',
                        '渗漏未处理就离开', '污染扩大', '有渗漏先处理再离开', '仍有渗漏就停', '现场确认')
                )
                WHEN 'standard-work-pipeline-download' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('p1', 2, 'prep', '核对下载流程和阀门', '阀门状态和下载方案一致',
                        '开错阀门', '窜油', '流程不对不得打开下载阀', '对不上就停', '流程核对'),
                    dynamicbusiness.v375_step('p2', 3, 'prep', '确认接收罐空容和当前液位', '空容够本次下载',
                        '空容不足仍下载', '冒罐', '空容不够就改罐或停止', '空容不够就停', '液位和空容'),
                    dynamicbusiness.v375_group('do', 4, '操作步骤'),
                    dynamicbusiness.v375_step('p3', 5, 'do', '按交底流量打开下载', '流量不超过交底',
                        '流量过大', '水击或冒罐', '超限就关小', '流量超限就停', '流量记录'),
                    dynamicbusiness.v375_step('p4', 6, 'do', '监看管压和接收罐液位', '压力和液位都在交底范围内',
                        '压力异常仍继续', '泄漏或冒罐', '压力或液位越限就关闭下载', '越限就停', '压力和液位'),
                    dynamicbusiness.v375_group('after', 7, '操作后检查'),
                    dynamicbusiness.v375_step('p5', 8, 'after', '关闭下载阀门并确认流量归零', '阀门关闭，流量为零',
                        '未关严', '继续进油', '流量未归零不得离开', '流量未归零就停', '关闭确认'),
                    dynamicbusiness.v375_step('p6', 9, 'after', '核对收油量和罐位', '收油量与罐位变化相符',
                        '账实不符未查', '混油或泄漏未发现', '不符先查再结束', '差额未说明就停', '收油量')
                )
                WHEN 'standard-work-waterway' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('s1', 2, 'prep', '确认船岸软管完好，油品和流向一致', '软管无破损，流向和油品与计划一致',
                        '软管破损或流向反了', '泄漏或混油', '软管或流向不对不得连通', '不对就停', '船岸核对'),
                    dynamicbusiness.v375_group('do', 3, '操作步骤'),
                    dynamicbusiness.v375_step('s2', 4, 'do', '按交底流速收油或发油', '流速不超过交底',
                        '流速过快拉脱软管', '泄漏', '超限就降低流速', '软管异常就停', '流速和开始时间'),
                    dynamicbusiness.v375_step('s3', 5, 'do', '监看船岸液位和压力', '液位和压力在交底范围内',
                        '压力突升仍继续', '软管破裂', '压力异常立即停止', '压力异常就停', '压力记录'),
                    dynamicbusiness.v375_group('after', 6, '操作后检查'),
                    dynamicbusiness.v375_step('s4', 7, 'after', '吹扫软管后断开', '软管内无残油，接口已封',
                        '带油断开', '码头污染', '先吹扫再断开', '未吹扫不得断开', '断开确认'),
                    dynamicbusiness.v375_step('s5', 8, 'after', '确认码头面无渗漏', '无可见渗漏',
                        '渗漏未处理', '水域污染', '有渗漏先围控再离开', '仍有渗漏就停', '现场确认')
                )
                WHEN 'standard-work-gas-unload' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('g1', 2, 'prep', '确认介质是液化气或氢，接口匹配', '介质和接口与计划一致',
                        '接口不匹配仍连接', '泄漏', '接口不对不得连接', '不匹配就停', '介质和接口核对'),
                    dynamicbusiness.v375_step('g2', 3, 'prep', '确认场地无明火，接地已接好', '无明火，接地导通',
                        '附近动火仍卸气', '着火', '有明火或未接地不得卸', '不满足就停', '场地确认'),
                    dynamicbusiness.v375_group('do', 4, '操作步骤'),
                    dynamicbusiness.v375_step('g3', 5, 'do', '连接后按交底压力卸气', '压力不超过交底',
                        '超压', '泄漏或破裂', '超压就停止', '超压就停', '压力记录'),
                    dynamicbusiness.v375_group('after', 6, '操作后检查'),
                    dynamicbusiness.v375_step('g4', 7, 'after', '泄压后断开，确认无泄漏', '压力已泄，接口无泄漏',
                        '带压断开', '气体喷出', '未泄压不得断开', '未泄压就停', '结束确认')
                )
                WHEN 'standard-work-inbound-check' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('i1', 2, 'prep', '核对到货单据和外观', '单据齐全，包装无破损',
                        '单据不符仍入库', '错料进库', '单据或包装不符就单独放开', '不符就停', '单据核对'),
                    dynamicbusiness.v375_group('do', 3, '操作步骤'),
                    dynamicbusiness.v375_step('i2', 4, 'do', '按单据清点数量和包装', '数量与单据一致',
                        '少点或多点未记', '账实不符', '差额当场记下', '点不清就停', '清点记录'),
                    dynamicbusiness.v375_group('after', 5, '操作后检查'),
                    dynamicbusiness.v375_step('i3', 6, 'after', '不合格品隔离并标明', '不合格品离开合格区，标识已贴',
                        '不合格混入合格区', '误用', '未隔离不得入库', '未隔离就停', '隔离记录')
                )
                WHEN 'standard-work-dosing' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('d1', 2, 'prep', '核对剂种、批号和加入量', '与交底一致',
                        '加错剂或加超量', '质量不合格', '剂种或加入量不对不得加入', '不对就停', '剂种和加入量'),
                    dynamicbusiness.v375_group('do', 3, '操作步骤'),
                    dynamicbusiness.v375_step('d2', 4, 'do', '按交底加入并记下实际加入量', '加入量在交底范围内',
                        '未计量就加入', '加多或加少', '没有计量不得结束这一步', '无法计量就停', '批号和加入量'),
                    dynamicbusiness.v375_group('after', 5, '操作后检查'),
                    dynamicbusiness.v375_step('d3', 6, 'after', '确认加剂点无泄漏', '阀门关闭，无渗漏',
                        '泄漏未处理', '药剂外溢', '有泄漏先处理再离开', '仍泄漏就停', '现场确认')
                )
                WHEN 'standard-work-tank-drain' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('td1', 2, 'prep', '确认油罐和脱水口', '罐号和脱水口与交底一致',
                        '开错罐', '跑油', '罐号不对不得开阀', '不对就停', '罐号确认'),
                    dynamicbusiness.v375_group('do', 3, '操作步骤'),
                    dynamicbusiness.v375_step('td2', 4, 'do', '打开脱水阀，见到油就关闭', '出水后见油即关',
                        '见油后继续放', '油品损失和污染', '见油立即关闭', '见油不关就停', '脱水量'),
                    dynamicbusiness.v375_group('after', 5, '操作后检查'),
                    dynamicbusiness.v375_step('td3', 6, 'after', '确认阀门关严且口外无渗漏', '阀门关闭，地面无油',
                        '阀门未关严', '持续跑油', '未关严不得离开', '仍渗漏就停', '关闭确认')
                )
                WHEN 'standard-work-tank-gauge' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('tg1', 2, 'prep', '确认计量口和量具', '罐号正确，量具可用',
                        '量错罐', '库存失真', '罐号不对不得开计量口', '不对就停', '罐号确认'),
                    dynamicbusiness.v375_group('do', 3, '操作步骤'),
                    dynamicbusiness.v375_step('tg2', 4, 'do', '量油高和水高', '两个读数都已记下',
                        '只量一个数', '不能算库存', '缺一个数就重量', '读数不稳定就停', '油高和水高'),
                    dynamicbusiness.v375_group('after', 5, '操作后检查'),
                    dynamicbusiness.v375_step('tg3', 6, 'after', '盖好计量口', '计量口已关闭',
                        '口未盖', '油气逸出或落入杂物', '未盖好不得离开', '未盖好就停', '关闭确认')
                )
                WHEN 'standard-work-tank-sample' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('ts1', 2, 'prep', '确认采样口、样瓶和采样高度', '与交底一致，样瓶清洁',
                        '样瓶不洁或高度不对', '样品不能代表油品', '不对就更换后再采', '条件不对就停', '采样准备'),
                    dynamicbusiness.v375_group('do', 3, '操作步骤'),
                    dynamicbusiness.v375_step('ts2', 4, 'do', '按规定高度取样', '样品量和高度符合交底',
                        '混样', '结论不能用', '高度不对就重采', '无法按高度采就停', '样品编号'),
                    dynamicbusiness.v375_group('after', 5, '操作后检查'),
                    dynamicbusiness.v375_step('ts3', 6, 'after', '封样、贴标签，关闭采样口', '标签齐全，采样口关闭',
                        '样品无标识', '用错样品', '无标签不得送检', '未密封就停', '样品标签')
                )
                WHEN 'standard-work-tank-entry' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('te1', 2, 'prep', '确认受限空间许可已批准且未过期', '许可为已许可，有效期覆盖本次进罐',
                        '无许可进罐', '中毒或无法撤出', '许可未批准不得打开人孔作业', '许可无效就停', '许可编号'),
                    dynamicbusiness.v375_step('te2', 3, 'prep', '隔离油罐并检测气体', '与运行系统隔离，可燃气体、氧含量和毒害气体在限值内',
                        '未隔离或气体不合格仍进入', '中毒或爆炸', '不合格先通风，不得进入', '任一项不合格就停', '隔离和气体检测'),
                    dynamicbusiness.v375_step('te3', 4, 'prep', '在人孔设置监护并清点人员和工具', '监护在岗，进罐人员和工具已登记',
                        '无人监护进入', '遇险无法施救', '没有监护不得进入', '监护不在岗就停', '人员和工具登记'),
                    dynamicbusiness.v375_group('do', 5, '操作步骤'),
                    dynamicbusiness.v375_step('te4', 6, 'do', '沿检查路线查看内壁和附件', '检查路线走完，缺陷已记下',
                        '漏看内壁或附件', '缺陷遗留', '未走完路线不得撤出结束', '气体变坏或联络中断就撤出', '缺陷记录'),
                    dynamicbusiness.v375_group('after', 7, '操作后检查'),
                    dynamicbusiness.v375_step('te5', 8, 'after', '人员撤出并清点工具', '人数和工具与进入时一致',
                        '有人留在罐内', '中毒', '人数不一致不得关闭人孔', '不一致就停', '撤出清点'),
                    dynamicbusiness.v375_step('te6', 9, 'after', '关闭人孔并确认隔离仍在', '人孔关闭，隔离未擅自解除',
                        '未关人孔', '人员误入', '未关闭不得离开', '未关闭就停', '关闭确认')
                )
                WHEN 'standard-work-tank-clean' THEN jsonb_build_array(
                    dynamicbusiness.v375_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v375_step('tc1', 2, 'prep', '确认受限空间许可、隔离和气体合格', '许可有效，已隔离，气体在限值内',
                        '条件不够仍清罐', '中毒或着火', '任一项不满足不得进入', '不满足就停', '许可、隔离和气体检测'),
                    dynamicbusiness.v375_step('tc2', 3, 'prep', '准备接收残油的容器和监护', '容器已到位，入口有人监护',
                        '残油无去处或无人监护', '污染或无法施救', '容器或监护未好不得开始', '未就绪就停', '容器和监护确认'),
                    dynamicbusiness.v375_group('do', 4, '操作步骤'),
                    dynamicbusiness.v375_step('tc3', 5, 'do', '清出残油和沉积物到指定容器', '罐内清出物都进入指定容器',
                        '残油落地', '污染和着火', '不得把清出物倒在地面', '容器满了或气体变坏就停', '清出量'),
                    dynamicbusiness.v375_group('after', 6, '操作后检查'),
                    dynamicbusiness.v375_step('tc4', 7, 'after', '清点人员、工具，关闭人孔', '人数和工具一致，人孔关闭',
                        '工具留在罐内', '下次作业隐患', '不一致不得关闭后离开', '不一致就停', '清点记录'),
                    dynamicbusiness.v375_step('tc5', 8, 'after', '确认清出物容器已封闭', '容器封闭并标明',
                        '敞口存放残油', '油气积聚', '未封闭不得结束', '未封闭就停', '容器确认')
                )
                ELSE NULL
            END;
            IF v_steps IS NULL THEN
                CONTINUE;
            END IF;

            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    tenant_id, entity_type_code, model_id, name, code, sort, status,
                    work_content, step_tree_json, creator, updater, deleted)
                SELECT $1, 'standard_work', $2, $3, $4, $5, 1, $6, $7, 'V375', 'V375', false
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.code = $4
                )
            $c$, v_table, v_table)
            USING rec.tenant_id, v_model_id, spec.name, spec.code, spec.sort_no, spec.content, v_steps;

            EXECUTE format($c$
                UPDATE dynamicbusiness.%I
                SET name = $1, work_content = $2, step_tree_json = $3, update_time = CURRENT_TIMESTAMP
                WHERE deleted = false AND code = $4
            $c$, v_table)
            USING spec.name, spec.content, v_steps, spec.code;

            EXECUTE format(
                'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND code = $1 ORDER BY id LIMIT 1',
                v_table
            ) INTO v_work_id USING spec.code;

            SELECT id INTO v_cat_id FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = spec.category_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_work_id IS NOT NULL AND v_cat_id IS NOT NULL
               AND to_regclass('dynamicbusiness.' || v_link) IS NOT NULL THEN
                EXECUTE format($c$
                    INSERT INTO dynamicbusiness.%I (
                        category_id, entity_id, entity_model_id, creator, updater, deleted, tenant_id, entity_type_code)
                    SELECT %s, %s, %s, 'V375', 'V375', false, %s, 'standard_work'
                    WHERE NOT EXISTS (
                        SELECT 1 FROM dynamicbusiness.%I own
                        WHERE own.deleted = false AND own.entity_type_code = 'standard_work'
                          AND own.entity_id = %s AND own.category_id = %s
                    )
                $c$, v_link, v_cat_id, v_work_id, v_model_id, rec.tenant_id, v_link, v_work_id, v_cat_id);
            END IF;

            IF spec.permit_code IS NOT NULL AND v_work_id IS NOT NULL
               AND to_regclass('dynamicbusiness.' || v_permit_table) IS NOT NULL
               AND to_regclass('dynamicbusiness.' || v_rel) IS NOT NULL THEN
                EXECUTE format(
                    'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND code = $1 ORDER BY id LIMIT 1',
                    v_permit_table
                ) INTO v_permit_id USING spec.permit_code;
                IF v_permit_id IS NOT NULL THEN
                    EXECUTE format($c$
                        INSERT INTO dynamicbusiness.%I (
                            source_entity_id, target_entity_id, relation_type, field_code,
                            source_model_code, target_model_code,
                            source_entity_type_code, target_entity_type_code,
                            creator, updater, deleted, tenant_id, status)
                        SELECT %s, %s, 'ENTITY_REF_MULTI', 'permit_type_ids',
                               'MODEL-standard-work', 'MODEL-permit-type',
                               'standard_work', 'permit_type',
                               'V375', 'V375', false, %s, 1
                        WHERE NOT EXISTS (
                            SELECT 1 FROM dynamicbusiness.%I own
                            WHERE own.deleted = false AND own.field_code = 'permit_type_ids'
                              AND own.source_entity_id = %s AND own.target_entity_id = %s
                        )
                    $c$, v_rel, v_work_id, v_permit_id, rec.tenant_id, v_rel, v_work_id, v_permit_id);
                END IF;
            END IF;
        END LOOP;
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v375_step(text, integer, text, text, text, text, text, text, text, text);
DROP FUNCTION dynamicbusiness.v375_group(text, integer, text);
