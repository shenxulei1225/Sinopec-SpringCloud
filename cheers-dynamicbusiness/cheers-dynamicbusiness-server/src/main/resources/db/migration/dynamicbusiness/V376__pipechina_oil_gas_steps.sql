-- 只补国家管网相关的油库作业和天然气站场作业。
-- 步骤按公开规程写：石油库装卸、液体石油产品静电、成品油下载防憋压、天然气管道工艺运行。
-- 许可仍只记在作业上。这些油库和天然气作业不新增动火、受限空间、吊装引用。
-- 裂解炉、加剂、油田巡检不在本次。

CREATE OR REPLACE FUNCTION dynamicbusiness.v376_group(p_key text, p_order int, p_title text)
RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key, 'order', p_order, 'actionId', '', 'paramSlots', '[]'::jsonb,
        'nodeType', 'GROUP', 'required', true,
        'stepDescription', p_title, 'detailDescription', p_title
    );
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v376_step(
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
    v_table text;
    v_link text;
    v_model_link text;
    v_steps jsonb;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        v_link := 'dynamic_category_entity_link_t' || rec.tenant_id::text;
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
        WHERE tenant_id = rec.tenant_id AND code = 'sw-cat-gas' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_cat_id IS NULL THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                v_root_id, '天然气', 'sw-cat-gas', 'standard_work', 2, 7, 1, '天然气',
                'V376', 'V376', false, rec.tenant_id, 'standard_work_root'
            ) RETURNING id INTO v_cat_id;
        END IF;
        UPDATE dynamicbusiness.dynamic_category
        SET name = '天然气', parent_id = v_root_id, level = 2, sort = 7,
            tree_path = '/' || v_root_id::text || '/' || v_cat_id::text || '/',
            update_time = CURRENT_TIMESTAMP
        WHERE id = v_cat_id;
        INSERT INTO dynamicbusiness.dynamic_model_category_relation (
            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
            model_code, category_code
        )
        SELECT v_model_id, v_cat_id, 'standard_work', 7, 'V376', 'V376', false, rec.tenant_id,
               'MODEL-standard-work', 'sw-cat-gas'
        WHERE NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
            WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
              AND own.model_code = 'MODEL-standard-work' AND own.category_code = 'sw-cat-gas'
        );
        IF to_regclass('dynamicbusiness.' || v_model_link) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code)
                SELECT %s, %s, 'standard_work', 7, 'V376', 'V376', false, %s,
                       'MODEL-standard-work', 'sw-cat-gas'
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.model_code = 'MODEL-standard-work'
                      AND own.category_code = 'sw-cat-gas'
                )
            $c$, v_model_link, v_model_id, v_cat_id, rec.tenant_id, v_model_link);
        END IF;

        FOR spec IN
            SELECT * FROM (VALUES
                ('standard-work-unload', '卸油作业',
                 '汽车罐车向油库油罐卸油。开盖前接地，液位到百分之九十报警、百分之九十五停止进油。',
                 'sw-cat-transfer', 20),
                ('standard-work-pipeline-download', '管输下载作业',
                 '长输管道向配套油库下载。先与油库共同确认流程，一人操作、一人监护，防止憋压和水击。',
                 'sw-cat-transfer', 21),
                ('standard-work-waterway', '水路收发油',
                 '码头船岸收发油。先接地后接管，作业后先拆管后拆接地。雷雨暂停。',
                 'sw-cat-transfer', 22),
                ('standard-work-tank-drain', '油罐脱水',
                 '在罐外脱水口放水，见到油立即关闭。不进入油罐。',
                 'sw-cat-transfer', 26),
                ('standard-work-tank-gauge', '油罐计量',
                 '静置后再检尺。上提速度不大于每秒零点五米。不进入油罐。',
                 'sw-cat-transfer', 27),
                ('standard-work-tank-sample', '油罐采样',
                 '静置后再采样。工具接地，下落速度不大于每秒一米。不进入油罐。',
                 'sw-cat-transfer', 28),
                ('standard-work-gas-switch', '分输流程切换',
                 '调控中心同意后切换分输流程。先开后关。球阀前后压差大于零点五兆帕时先平衡再开。',
                 'sw-cat-gas', 40),
                ('standard-work-gas-pig', '清管收发',
                 '按批准的清管方案发送和接收清管器。开盲板前确认筒内压力为零。',
                 'sw-cat-gas', 41),
                ('standard-work-gas-vent', '站场放空',
                 '先全开球阀，再用节流阀控制放空量。放空区设警戒。',
                 'sw-cat-gas', 42),
                ('standard-work-gas-drain', '分离器排污',
                 '分离器退出运行并降压到一兆帕后再排污。排污区设警戒。',
                 'sw-cat-gas', 43)
            ) AS t(code, name, content, category_code, sort_no)
        LOOP
            v_steps := CASE spec.code
                WHEN 'standard-work-unload' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('u1', 2, 'prep', '确认天气适合接卸', '无强雷雨',
                        '强雷雨仍卸油', '雷击引燃', '强雷雨暂停收发和输转', '强雷雨就停', '天气确认'),
                    dynamicbusiness.v376_step('u2', 3, 'prep', '核对车号、油品牌号、数量和铅封', '与通知单一致，铅封完好',
                        '卸错油品', '混油', '不符不得开盖', '对不上就停', '车号和油品核对'),
                    dynamicbusiness.v376_step('u3', 4, 'prep', '确认接收罐液位和空容', '空容够本次来油，高液位报警可用',
                        '空容不足仍卸', '冒罐', '空容不够不得连接', '空容不够就停', '液位和空容'),
                    dynamicbusiness.v376_step('u4', 5, 'prep', '车辆熄火后，在开盖前接好静电接地', '接地夹接在专用端子，距卸油口大于一点五米，报警正常',
                        '开盖后才接地，或夹在卸油口', '静电引燃', '接地报警不正常不得开盖', '接地不合格就停', '接地确认'),
                    dynamicbusiness.v376_step('u5', 6, 'prep', '穿防静电服，使用防爆工具', '服装和工具符合要求',
                        '化纤服装或铁器敲击', '火花引燃', '不符合不得开始卸油', '防护不对就停', '人员确认'),
                    dynamicbusiness.v376_group('do', 7, '操作步骤'),
                    dynamicbusiness.v376_step('u6', 8, 'do', '连接导静电软管，鹤管伸到距罐底不大于零点二米', '软管导静电，管口靠近罐底，不喷溅',
                        '喷溅卸油', '静电积聚', '管口未到位不得开阀', '仍喷溅就停', '连接确认'),
                    dynamicbusiness.v376_step('u7', 9, 'do', '初速不大于每秒一米，有人监护卸油', '初速不大于每秒一米，监护在场',
                        '初速过快', '静电引燃', '超初速就关小', '无人监护就停', '开始时间和流速'),
                    dynamicbusiness.v376_step('u8', 10, 'do', '监看液位', '到罐容百分之九十报警并减少进油，到百分之九十五停止进油',
                        '高液位仍满速进油', '冒罐', '百分之九十减速，百分之九十五停', '到百分之九十五仍进油就停', '液位记录'),
                    dynamicbusiness.v376_group('after', 11, '操作后检查'),
                    dynamicbusiness.v376_step('u9', 12, 'after', '静置后再检尺、测温和采样', '汽车罐车静置不少于十五分钟',
                        '未静置就检尺', '静电引燃', '时间不够不得检尺', '未到静置时间就停', '静置时间'),
                    dynamicbusiness.v376_step('u10', 13, 'after', '关阀、收鹤管，盖好罐口后再拆接地', '先拆管后拆接地',
                        '先拆接地', '拆线时放电', '罐口未盖不得拆接地', '顺序反了就停', '结束确认')
                )
                WHEN 'standard-work-pipeline-download' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('p1', 2, 'prep', '与配套油库办理联系，共同确认下载流程', '站库双方确认罐号、阀门和空容',
                        '单方切换流程', '憋压或卸错罐', '未共同确认不得开下载', '流程未确认就停', '联系单'),
                    dynamicbusiness.v376_step('p2', 3, 'prep', '开操作票，一人操作、一人监护', '操作票已审，监护在场',
                        '独自切换', '开错阀造成憋压', '无票或无监护不得操作', '缺监护就停', '操作票'),
                    dynamicbusiness.v376_step('p3', 4, 'prep', '确认接收罐罐根阀已打开', '罐根阀全开',
                        '罐根阀未开就下载', '下载线憋压、水击泄放', '罐根阀未开不得导通下载', '罐根阀未开就停', '阀门状态'),
                    dynamicbusiness.v376_step('p4', 5, 'prep', '热油下载时确认进站温度', '进站温度高于所输油品凝点三摄氏度',
                        '温度过低仍下载', '凝管', '温度不够不得下载热油', '低于凝点加三摄氏度就停', '进站温度'),
                    dynamicbusiness.v376_group('do', 6, '操作步骤'),
                    dynamicbusiness.v376_step('p5', 7, 'do', '按先开后关导通新流程，再关原流程', '新流程已导通并确认，才关原流程',
                        '先关后开', '憋压、水击', '新流程未确认不得关原阀', '顺序反了就停', '阀门顺序'),
                    dynamicbusiness.v376_step('p6', 8, 'do', '缓慢开关阀门，站控监视压力、流量和液位', '三个参数都在交底范围内',
                        '快速开关或无人监视', '水击或冒罐', '压力突升立即停下载', '压力突升或液位到安全高度就停', '压力、流量、液位'),
                    dynamicbusiness.v376_group('after', 9, '操作后检查'),
                    dynamicbusiness.v376_step('p7', 10, 'after', '到量后关闭下载并确认流量归零', '阀门关闭，流量为零',
                        '未关严', '继续进油', '流量未归零不得离开', '流量未归零就停', '关闭确认'),
                    dynamicbusiness.v376_step('p8', 11, 'after', '核对收油量、罐位，归档操作票', '收油量与罐位变化相符，操作票已归档',
                        '账实不符未查', '混油或泄漏未发现', '不符先查再结束', '差额未说明就停', '收油量和操作票')
                )
                WHEN 'standard-work-waterway' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('s1', 2, 'prep', '确认天气，核对船号、油品和流向', '无强雷雨，油品和流向与计划一致',
                        '雷雨或流向反了仍作业', '着火或混油', '强雷雨暂停，流向不对不得连通', '不满足就停', '船岸核对'),
                    dynamicbusiness.v376_step('s2', 3, 'prep', '先把船体与码头接地端连接，再接管', '先接地后接管，软管电气连续性合格',
                        '先接管后接地', '静电引燃', '连续性不合格不得输送', '未接地就停', '接地和连续性'),
                    dynamicbusiness.v376_group('do', 4, '操作步骤'),
                    dynamicbusiness.v376_step('s3', 5, 'do', '初速不大于每秒一米，入口浸没后不大于每秒七米', '不从舱口直接灌装',
                        '喷溅或超速', '静电积聚', '超速就降低', '仍喷溅就停', '流速'),
                    dynamicbusiness.v376_step('s4', 6, 'do', '专人监护，监看船岸液位和压力', '液位和压力在交底范围内',
                        '压力突升仍继续', '软管破裂', '压力异常立即停止', '压力异常就停', '压力和液位'),
                    dynamicbusiness.v376_group('after', 7, '操作后检查'),
                    dynamicbusiness.v376_step('s5', 8, 'after', '静置后再检尺', '一般静置不少于十分钟；舱容大于五千立方米静置不少于三十分钟',
                        '未静置就检尺', '静电引燃', '时间不够不得检尺', '未到时间就停', '静置时间'),
                    dynamicbusiness.v376_step('s6', 9, 'after', '先拆管，再拆船体接地', '先拆管后拆接地，码头面无渗漏',
                        '先拆接地', '拆线放电或残油落地', '有渗漏先围控', '顺序反了或仍渗漏就停', '结束确认')
                )
                WHEN 'standard-work-tank-drain' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('td1', 2, 'prep', '确认罐号和脱水口，人员不进入油罐', '罐号与交底一致，人在罐外',
                        '开错罐或进入油罐', '跑油或受限空间风险', '罐号不对不得开阀', '要进人孔就停，改走进罐作业', '罐号确认'),
                    dynamicbusiness.v376_group('do', 3, '操作步骤'),
                    dynamicbusiness.v376_step('td2', 4, 'do', '打开脱水阀，见到油立即关闭', '出水后见油即关',
                        '见油后继续放', '油品损失和污染', '见油立即关闭', '见油不关就停', '脱水量'),
                    dynamicbusiness.v376_group('after', 5, '操作后检查'),
                    dynamicbusiness.v376_step('td3', 6, 'after', '确认阀门关严，口外无油', '阀门关闭，地面无油',
                        '未关严', '持续跑油', '未关严不得离开', '仍渗漏就停', '关闭确认')
                )
                WHEN 'standard-work-tank-gauge' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('tg1', 2, 'prep', '确认静置时间已到', '一般静置不少于十分钟；罐容大于五千立方米不少于三十分钟',
                        '进油后立即检尺', '静电引燃', '时间不够不得开计量口作业', '未到时间就停', '静置时间'),
                    dynamicbusiness.v376_step('tg2', 3, 'prep', '确认罐号，量具金属部分接地', '罐号正确，量具已接地',
                        '量错罐或工具不接地', '库存失真或放电', '未接地不得放入', '不对就停', '量具确认'),
                    dynamicbusiness.v376_group('do', 4, '操作步骤'),
                    dynamicbusiness.v376_step('tg3', 5, 'do', '量油高和水高', '下落不大于每秒一米，上提不大于每秒零点五米',
                        '猛拉快提', '静电放电', '超速就放慢', '超速就停', '油高和水高'),
                    dynamicbusiness.v376_group('after', 6, '操作后检查'),
                    dynamicbusiness.v376_step('tg4', 7, 'after', '盖好计量口', '计量口已关闭',
                        '口未盖', '油气逸出', '未盖好不得离开', '未盖好就停', '关闭确认')
                )
                WHEN 'standard-work-tank-sample' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('ts1', 2, 'prep', '确认静置时间、采样口和样瓶', '静置时间已到，样瓶清洁，采样高度与交底一致',
                        '未静置或样瓶不洁', '样品不能用或静电引燃', '条件不对不得采样', '不满足就停', '采样准备'),
                    dynamicbusiness.v376_group('do', 3, '操作步骤'),
                    dynamicbusiness.v376_step('ts2', 4, 'do', '工具接地后按规定高度取样', '下落不大于每秒一米，上提不大于每秒零点五米',
                        '工具不接地或超速', '静电放电', '超速或未接地就停止', '未接地就停', '样品编号'),
                    dynamicbusiness.v376_group('after', 5, '操作后检查'),
                    dynamicbusiness.v376_step('ts3', 6, 'after', '封样、贴标签，关闭采样口', '标签齐全，采样口关闭',
                        '无标识或口未关', '用错样品或油气逸出', '无标签不得送检', '未密封或未关口就停', '样品标签')
                )
                WHEN 'standard-work-gas-switch' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('gs1', 2, 'prep', '取得调控中心同意', '调度已同意本次切换',
                        '未经调度切换', '全线工况紊乱', '未同意不得操作', '未同意就停', '调度指令'),
                    dynamicbusiness.v376_step('gs2', 3, 'prep', '对照作业指导确认流程，安排监护', '流程无误，监护在场',
                        '流程看错', '串压或中断供气', '流程不对不得开阀', '无监护就停', '流程确认'),
                    dynamicbusiness.v376_group('do', 4, '操作步骤'),
                    dynamicbusiness.v376_step('gs3', 5, 'do', '先开后关', '新流程导通并确认后，才关原流程',
                        '先关后开', '憋压或断气', '新流程未确认不得关原阀', '顺序反了就停', '阀门顺序'),
                    dynamicbusiness.v376_step('gs4', 6, 'do', '高低压衔接时先导通低压，切断时先切高压', '顺序与压力高低一致',
                        '高压直接串入低压', '超压', '顺序不对不得继续', '顺序反了就停', '压力确认'),
                    dynamicbusiness.v376_step('gs5', 7, 'do', '球阀全开或全关，压差大时先平衡', '前后压差大于零点五兆帕时，先平衡再开，开后关旁通',
                        '用球阀限流，或大压差硬开', '阀门损坏或气流冲击', '压差未降不得打开球阀', '压差仍大于零点五兆帕就停', '压差'),
                    dynamicbusiness.v376_step('gs6', 8, 'do', '主路调压故障时切到热备支路', '备用支路进出口已全开，能自动或手动切上',
                        '无备用仍硬撑', '供气中断或超压', '安全截断后先查明原因再复位', '原因不明不得复位', '切换记录'),
                    dynamicbusiness.v376_group('after', 9, '操作后检查'),
                    dynamicbusiness.v376_step('gs7', 10, 'after', '核对分输压力和流量', '压力、流量与调度指令一致',
                        '参数偏离未报告', '用户超压或欠压', '偏离立即报告调度', '偏离未处理就停', '压力和流量')
                )
                WHEN 'standard-work-gas-pig' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('gp1', 2, 'prep', '确认清管方案已批准，人员已交底', '方案已批，发球和跟踪人员在岗',
                        '无方案发球', '卡球或设备损坏', '未批准不得装球', '人员未到位就停', '方案和交底'),
                    dynamicbusiness.v376_step('gp2', 3, 'prep', '确认收球站已切到收球流程', '收球流程导通，管段阀门手动全开并取消自动截断',
                        '收球未就绪就发球', '清管器冲击截断阀', '收球未确认不得发球', '自动截断未取消就停', '流程确认'),
                    dynamicbusiness.v376_step('gp3', 4, 'prep', '清管器安装信号发射器', '信号装置可用，跟踪人已就位',
                        '无法跟踪', '丢失清管器位置', '无信号不得装入', '跟踪未就位就停', '信号确认'),
                    dynamicbusiness.v376_group('do', 5, '操作步骤'),
                    dynamicbusiness.v376_step('gp4', 6, 'do', '确认筒内压力为零后开盲板', '压力表为零，放空阀和排污阀全开，人不站在盲板正面',
                        '带压开盲板', '盲板飞出伤人', '压力不为零不得开', '压力未到零就停', '压力确认'),
                    dynamicbusiness.v376_step('gp5', 7, 'do', '装入清管器，关盲板，平衡压力后发送', '前后压力平衡后才导通发球流程',
                        '未平衡就发送', '清管器猛冲', '未平衡不得打开发球阀', '未平衡就停', '发送时间'),
                    dynamicbusiness.v376_step('gp6', 8, 'do', '跟踪清管器通过阀室直至进站', '过阀室有汇报，进站前继续跟踪',
                        '丢失位置仍不管', '卡堵未知', '失去信号立即报告并按方案暂停', '失去信号就停并报告', '跟踪记录'),
                    dynamicbusiness.v376_group('after', 9, '操作后检查'),
                    dynamicbusiness.v376_step('gp7', 10, 'after', '确认到球后切回收球流程并取球', '再次确认筒内压力为零后开盲板',
                        '未到球就开筒，或带压开盲板', '气体喷出', '压力不为零不得开', '压力未到零就停', '收球时间'),
                    dynamicbusiness.v376_step('gp8', 11, 'after', '分析并处置清出的污物', '污物有记录，不随意排放',
                        '污物落地', '污染', '未分析不得丢弃', '无去处就停', '污物记录')
                )
                WHEN 'standard-work-gas-vent' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('gv1', 2, 'prep', '取得调度同意并设置警戒', '调度已同意。放空管五十米内无车辆和行人，一百米内无明火，顺风二百米内无明火',
                        '有明火或行人仍放空', '着火或中毒', '警戒不满足不得打开放空', '警戒内有人或有火就停', '调度指令和警戒'),
                    dynamicbusiness.v376_group('do', 3, '操作步骤'),
                    dynamicbusiness.v376_step('gv2', 4, 'do', '先全开放空球阀，再用节流阀控制放空量', '球阀全开，流量由节流阀控制',
                        '用球阀节流', '阀门损坏、气流冲击', '球阀不得半开限流', '未全开球阀就停', '放空开始时间'),
                    dynamicbusiness.v376_step('gv3', 5, 'do', '监视压力下降', '压力按交底下降，现场无明火',
                        '压力不降或附近出现火源', '未放空或着火', '出现火源立即关闭', '出现火源或压力异常就停', '压力记录'),
                    dynamicbusiness.v376_group('after', 6, '操作后检查'),
                    dynamicbusiness.v376_step('gv4', 7, 'after', '先关节流阀，再关球阀', '节流阀先关，球阀后关',
                        '先关球阀', '节流阀被气流损坏', '顺序反了立即改正', '顺序反了就停', '关闭确认'),
                    dynamicbusiness.v376_step('gv5', 8, 'after', '确认自动放空阀上游手动球阀恢复常开', '安全阀上游手动球阀全开',
                        '安全通路被关死', '超压不能泄放', '未恢复不得结束', '未恢复就停', '阀门状态')
                )
                WHEN 'standard-work-gas-drain' THEN jsonb_build_array(
                    dynamicbusiness.v376_group('prep', 1, '操作前准备'),
                    dynamicbusiness.v376_step('gd1', 2, 'prep', '选择上风向并设置警戒', '排污池五十米内无车辆和行人，一百米内无明火，顺风二百米内无明火',
                        '下风向或有明火仍排污', '着火或人员中毒', '警戒不满足不得排污', '有人或有火就停', '警戒确认'),
                    dynamicbusiness.v376_step('gd2', 3, 'prep', '分离器退出运行并降压', '进出口截断阀关闭，压力降到一兆帕',
                        '带运行压力排污', '液体和气体喷出', '压力未降到一兆帕不得开排污', '压力未到就停', '压力确认'),
                    dynamicbusiness.v376_group('do', 4, '操作步骤'),
                    dynamicbusiness.v376_step('gd3', 5, 'do', '做好防静电后控制排污阀开度', '排污球阀全开，开度由排污阀控制',
                        '一次全开喷溅', '静电或污染', '开度过大就关小', '喷溅失控就停', '排污量'),
                    dynamicbusiness.v376_group('after', 6, '操作后检查'),
                    dynamicbusiness.v376_step('gd4', 7, 'after', '先关排污阀，再关球阀', '排污阀先关，球阀后关',
                        '先关球阀', '阀芯被冲蚀', '顺序反了立即改正', '顺序反了就停', '关闭确认'),
                    dynamicbusiness.v376_step('gd5', 8, 'after', '污物妥善处置，分离器按调度恢复', '污物不随意排放，恢复已报告调度',
                        '污物落地或擅自投运', '污染或工况突变', '未报告调度不得投运', '调度未同意就停', '处置和恢复记录')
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
                SELECT $1, 'standard_work', $2, $3, $4, $5, 1, $6, $7, 'V376', 'V376', false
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
                    SELECT %s, %s, %s, 'V376', 'V376', false, %s, 'standard_work'
                    WHERE NOT EXISTS (
                        SELECT 1 FROM dynamicbusiness.%I own
                        WHERE own.deleted = false AND own.entity_type_code = 'standard_work'
                          AND own.entity_id = %s AND own.category_id = %s
                    )
                $c$, v_link, v_cat_id, v_work_id, v_model_id, rec.tenant_id, v_link, v_work_id, v_cat_id);
            END IF;
        END LOOP;
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v376_step(text, integer, text, text, text, text, text, text, text, text);
DROP FUNCTION dynamicbusiness.v376_group(text, integer, text);
