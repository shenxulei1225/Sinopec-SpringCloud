-- 标准作业的步骤按节点数组展示，详情不再要求先挂一条动作。
-- 把留下的作业写成操作前准备、操作步骤、操作后检查，步骤按作业指导书写全。

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET type_config = jsonb_set(type_config, '{editorKind}', '"step_tree"'::jsonb),
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'standard_work'
  AND field_code = 'step_tree_json';

CREATE OR REPLACE FUNCTION dynamicbusiness.v373_group(p_key text, p_order int, p_title text)
RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key, 'order', p_order, 'actionId', '', 'paramSlots', '[]'::jsonb,
        'nodeType', 'GROUP', 'required', true,
        'stepDescription', p_title, 'detailDescription', p_title
    );
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v373_step(
    p_key text, p_order int, p_parent text,
    p_action text, p_acceptance text,
    p_hazard text, p_consequence text, p_control text,
    p_gas text, p_isolation text, p_protection text, p_guardian text,
    p_stop text, p_evidence text, p_permit boolean, p_emergency text
) RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key, 'order', p_order, 'parentNodeKey', p_parent,
        'actionId', '', 'paramSlots', '[]'::jsonb, 'nodeType', 'STEP', 'required', true,
        'stepDescription', p_action || '。合格：' || p_acceptance,
        'acceptance', p_acceptance, 'hazard', p_hazard, 'consequence', p_consequence,
        'control', p_control, 'gasLimit', p_gas, 'isolation', p_isolation,
        'protection', p_protection, 'guardianPost', p_guardian,
        'stopCondition', p_stop, 'evidence', p_evidence,
        'permitRequired', p_permit, 'emergency', p_emergency,
        'detailDescription', concat_ws(E'\n',
            '动作：' || p_action, '合格：' || p_acceptance,
            '危险：' || p_hazard, '后果：' || p_consequence, '控制：' || p_control,
            CASE WHEN p_gas <> '' THEN '气体限值：' || p_gas END,
            CASE WHEN p_isolation <> '' THEN '隔离：' || p_isolation END,
            CASE WHEN p_protection <> '' THEN '防护：' || p_protection END,
            CASE WHEN p_guardian <> '' THEN '监护岗位：' || p_guardian END,
            '停工：' || p_stop, '留下：' || p_evidence,
            '要许可：' || CASE WHEN p_permit THEN '是' ELSE '否' END,
            CASE WHEN p_emergency <> '' THEN '应急：' || p_emergency END
        )
    );
$$;

DO $$
DECLARE
    rec record;
    v_table text;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET
                work_content = '确认环境、许可、隔离和气体合格后，在入口监护下进入受限空间作业，结束后清点撤出。',
                step_tree_json = $j$%s$j$::jsonb,
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-confined'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v373_group('prep', 1, '操作前准备'),
                dynamicbusiness.v373_step('c1', 2, 'prep', '确认天气和环境适合进入', '无强对流，出入口和通风条件满足交底',
                    '恶劣天气或通风不足仍进入', '中毒或无法撤出', '不满足就改期，不得进入',
                    '', '', '', '', '环境不适合就停', '环境确认', true, ''),
                dynamicbusiness.v373_step('c2', 3, 'prep', '确认受限空间许可已批准且未过期', '许可为已许可，有效期覆盖本次进入',
                    '无许可或许可过期仍进入', '无许可作业', '没有已批准的许可不得进入',
                    '', '', '', '', '许可未批准或已过期就停', '许可编号', true, ''),
                dynamicbusiness.v373_step('c3', 4, 'prep', '与运行系统隔离并上锁挂牌', '隔离点已锁，挂牌与许可一致',
                    '未隔离进入', '中毒或窒息', '未上锁挂牌不得进入',
                    '', '隔离并上锁挂牌', '', '', '隔离未完成就停', '隔离确认', true, ''),
                dynamicbusiness.v373_step('c4', 5, 'prep', '打开并保持强制通风', '通风已启动，作业全程不中断',
                    '通风中断后继续作业', '窒息', '通风中断立即撤出',
                    '', '', '', '入口监护', '通风中断就停', '通风确认', true, '通风中断时撤出'),
                dynamicbusiness.v373_step('c5', 6, 'prep', '检测可燃气体、氧含量和毒害气体', '可燃气体低于爆炸下限百分之十，氧含量百分之十九点五到百分之二十三点五，毒害气体低于限值',
                    '气体不合格仍进入', '中毒或爆炸', '超限先通风，复测合格前不得进入',
                    '可燃气体低于爆炸下限百分之十；氧含量百分之十九点五到百分之二十三点五；毒害气体低于限值',
                    '', '', '入口监护', '任一项超限不得进入', '气体检测记录', true, '超限立即撤离'),
                dynamicbusiness.v373_step('c6', 7, 'prep', '在入口设置监护并清点人员、工具', '监护在岗，进入人员和工具已登记',
                    '无人监护进入', '遇险无法施救', '没有监护不得进入',
                    '', '', '按检测结果配备防护', '入口监护', '监护不在岗就停', '人员工具名单', true, ''),
                dynamicbusiness.v373_group('do', 8, '操作步骤'),
                dynamicbusiness.v373_step('c7', 9, 'do', '登记进入时间后进入', '进入人、进入时间已写下',
                    '未登记进入', '人数对不上', '未登记不得进入',
                    '', '保持隔离和通风', '呼吸防护', '入口监护', '监护不在岗就停', '进入时间', true, ''),
                dynamicbusiness.v373_step('c8', 10, 'do', '在持续通风和监护下作业', '全程有人监护，作业人与监护能联络',
                    '监护离开后继续作业', '遇险无法施救', '监护离开立即撤出',
                    '', '保持隔离', '呼吸防护', '入口监护', '联络中断或监护离开就停', '作业过程', true, '监护人不得进入施救，按应急叫人'),
                dynamicbusiness.v373_step('c9', 11, 'do', '按许可要求复测气体', '复测仍在限值内才继续',
                    '气体变坏仍作业', '中毒或爆炸', '超限立即撤出并重新通风',
                    '复测仍满足进入前的限值', '', '', '入口监护', '复测超限就停', '复测记录', true, '超限立即撤离'),
                dynamicbusiness.v373_group('after', 12, '操作后检查'),
                dynamicbusiness.v373_step('c10', 13, 'after', '作业人撤出，清点人员和带入工具', '人数和工具与进入时一致',
                    '有人留在空间内', '中毒', '人数不一致不得离开',
                    '', '', '', '入口监护', '人数或工具对不上就停', '撤出清点', true, ''),
                dynamicbusiness.v373_step('c11', 14, 'after', '关闭入口并确认隔离状态', '入口已关闭，隔离未擅自解除',
                    '入口敞开或隔离被拆', '误入或窜气', '关闭并确认后才能离开',
                    '', '保持应有的隔离', '', '入口监护', '入口未关闭不得结束', '关闭确认', true, ''),
                dynamicbusiness.v373_step('c12', 15, 'after', '留下气体检测和进出记录', '进入前检测、复测和进出时间都在',
                    '没有记录就结束', '无法追溯', '缺任一条不得结束',
                    '', '', '', '', '记录不全不得结束', '气体检测和进出记录', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET
                work_content = '动火许可批准后清理现场、确认隔离和气体，由点名焊工施焊，熄火复查后再交焊缝检测。',
                step_tree_json = $j$%s$j$::jsonb,
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-weld'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v373_group('prep', 1, '操作前准备'),
                dynamicbusiness.v373_step('w1', 2, 'prep', '确认动火许可已批准且未过期', '许可为已许可，有效期覆盖本次焊接',
                    '无许可动火', '着火', '没有已批准的许可不得动火',
                    '', '', '', '动火监护', '许可未批准或已过期就停', '许可编号', true, ''),
                dynamicbusiness.v373_step('w2', 3, 'prep', '点名焊工和动火监护', '焊工和监护都已到场并写下姓名',
                    '无证施焊或无人监护', '着火无人处置', '焊工未点名或监护不在不得动火',
                    '', '', '焊工防护', '动火监护', '人未到齐就停', '焊工和监护姓名', true, ''),
                dynamicbusiness.v373_step('w3', 4, 'prep', '清理周围可燃物并设置警戒', '可燃物已清走，警戒内无无关人员',
                    '焊渣引燃可燃物', '着火', '未清场不得动火',
                    '', '', '', '动火监护', '清场未完成就停', '清场确认', true, ''),
                dynamicbusiness.v373_step('w4', 5, 'prep', '确认压力已降到交底，隔离已上锁', '压力符合交底，隔离点已锁',
                    '带压动火', '泄漏着火', '未隔离不得动火',
                    '', '隔离并上锁', '', '', '隔离无效就停', '隔离和压力确认', true, ''),
                dynamicbusiness.v373_step('w5', 6, 'prep', '检测可燃气体和氧含量', '可燃气体低于爆炸下限百分之十，氧含量百分之十九点五到百分之二十三点五',
                    '可燃气体聚集', '爆炸', '超限先通风，不得动火',
                    '可燃气体低于爆炸下限百分之十；氧含量百分之十九点五到百分之二十三点五',
                    '', '', '动火监护', '任一项超限就停', '气体检测记录', true, '超限立即撤离'),
                dynamicbusiness.v373_group('do', 7, '操作步骤'),
                dynamicbusiness.v373_step('w6', 8, 'do', '检查坡口和组对', '坡口清洁，组对符合交底',
                    '坡口有油污仍施焊', '焊缝缺陷', '不合格先处理再焊',
                    '', '', '焊工防护', '动火监护', '坡口不合格就停', '焊前检查', true, ''),
                dynamicbusiness.v373_step('w7', 9, 'do', '按焊接工艺施焊', '电流、电压或整段视频已留下',
                    '工艺偏离或监护离开', '焊缝不合格或着火', '偏离工艺或监护离开立即停止',
                    '', '', '焊工防护', '动火监护', '气体超限或监护离开就停', '焊接参数或视频', true, '着火时停止并灭火'),
                dynamicbusiness.v373_group('after', 10, '操作后检查'),
                dynamicbusiness.v373_step('w8', 11, 'after', '熄火并复查现场和气体', '无余火，气体仍在限值内',
                    '余火复燃', '着火', '复查合格前不得离开',
                    '可燃气体低于爆炸下限百分之十', '', '', '动火监护', '仍有余火或气体超限不得离开', '复查记录', true, ''),
                dynamicbusiness.v373_step('w9', 12, 'after', '检查焊缝外观并交给无损检测', '外观完成，已交检测',
                    '未检测就复产', '缺陷泄漏', '结论未出不得复产',
                    '', '', '', '', '外观未完成不得移交', '外观记录', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET
                work_content = '吊装许可批准后检查吊具、清场、试吊，再把设备吊到指定位置并固定。',
                step_tree_json = $j$%s$j$::jsonb,
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-lift'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v373_group('prep', 1, '操作前准备'),
                dynamicbusiness.v373_step('l1', 2, 'prep', '确认吊装许可已批准且未过期', '许可为已许可，有效期覆盖本次吊装',
                    '无许可起吊', '吊物坠落', '没有已批准的许可不得起吊',
                    '', '', '', '吊装指挥', '许可未批准或已过期就停', '许可编号', true, ''),
                dynamicbusiness.v373_step('l2', 3, 'prep', '核对载荷、吊具额定和吊点', '吊具额定大于载荷，吊点与交底一致',
                    '超载或吊点错误', '吊物坠落', '核对不合格不得起吊',
                    '', '', '安全帽', '吊装指挥', '额定不足或吊点不对就停', '吊具和吊点确认', true, ''),
                dynamicbusiness.v373_step('l3', 4, 'prep', '设置警戒并清走无关人员', '警戒区内只有本次吊装人员',
                    '人员进入吊臂下方', '砸伤', '未清场不得起吊',
                    '', '', '安全帽', '吊装指挥', '警戒内有无关人员就停', '清场确认', true, ''),
                dynamicbusiness.v373_step('l4', 5, 'prep', '确认指挥、司索和司机到岗', '三个岗位都在，联络方式已约定',
                    '无人指挥起吊', '误操作', '岗位不齐不得起吊',
                    '', '', '', '吊装指挥', '岗位不齐就停', '到岗确认', true, ''),
                dynamicbusiness.v373_group('do', 6, '操作步骤'),
                dynamicbusiness.v373_step('l5', 7, 'do', '先试吊', '试吊离地后无异常才继续',
                    '试吊异常仍起吊', '吊物坠落', '试吊异常立即停止',
                    '', '', '安全帽', '吊装指挥', '试吊异常就停', '试吊记录', true, '异常时停止并撤离'),
                dynamicbusiness.v373_step('l6', 8, 'do', '按指挥信号正式起吊并到位', '信号明确，吊物到达指定位置',
                    '指挥不清仍继续', '碰撞或坠落', '信号中断立即停止',
                    '', '', '安全帽', '吊装指挥', '信号中断或人员进入警戒就停', '吊装过程', true, ''),
                dynamicbusiness.v373_group('after', 9, '操作后检查'),
                dynamicbusiness.v373_step('l7', 10, 'after', '就位并固定', '固定完成，吊具尚未摘除时人员不在吊物下',
                    '未固定就摘钩', '吊物滑落', '固定完成前不摘钩',
                    '', '', '', '吊装指挥', '未固定不得摘钩', '就位确认', true, ''),
                dynamicbusiness.v373_step('l8', 11, 'after', '摘钩并解除警戒', '吊臂已收回，警戒已解除',
                    '吊臂未收回就放人进入', '碰撞', '吊臂收回后才解除警戒',
                    '', '', '', '吊装指挥', '吊臂未收回不得解除警戒', '结束确认', true, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET
                work_content = '核对地下管线和运行参数后开挖。焊缝检测合格后按交底回填，并留下材料、照片和确认人。',
                step_tree_json = $j$%s$j$::jsonb,
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-excavate'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v373_group('prep', 1, '操作前准备'),
                dynamicbusiness.v373_step('d1', 2, 'prep', '核对地下管线、电缆和交底位置', '位置和交底一致',
                    '挖到带压管或电缆', '泄漏或触电', '对不上就停，先重新交底',
                    '', '', '', '', '位置对不上就停', '管线核对记录', false, ''),
                dynamicbusiness.v373_step('d2', 3, 'prep', '抄作业前压力、温度和流量', '三个数都已记下',
                    '带压开挖', '泄漏', '压力未降到交底要求就不开挖',
                    '', '确认隔离有效', '', '', '压力未降到要求就停', '运行参数快照', false, ''),
                dynamicbusiness.v373_step('d3', 4, 'prep', '设置围挡，沟边不堆土', '围挡已设，堆土离开沟边',
                    '堆土压塌边坡', '人员掩埋', '围挡和堆土未完成不得开挖',
                    '', '', '安全帽', '', '围挡未设就停', '围挡确认', false, ''),
                dynamicbusiness.v373_group('do', 5, '操作步骤'),
                dynamicbusiness.v373_step('d4', 6, 'do', '按交底放坡开挖', '边坡符合交底',
                    '边坡过陡', '塌方', '不按交底放坡就停',
                    '', '', '安全帽', '', '边坡不稳就停', '开挖过程', false, '塌方时撤出人员'),
                dynamicbusiness.v373_step('d5', 7, 'do', '测量沟槽深度和宽度', '深度和宽度达到交底',
                    '深度不够仍覆盖', '管道无法作业', '未达到交底不得交给下一项作业',
                    '', '', '', '', '尺寸不够就停', '深度照片和尺寸', false, ''),
                dynamicbusiness.v373_group('after', 8, '操作后检查'),
                dynamicbusiness.v373_step('d6', 9, 'after', '确认沟槽稳定', '边坡无开裂、无塌方',
                    '沟槽失稳', '人员掩埋', '人员离开不稳定边坡',
                    '', '', '安全帽', '', '边坡开裂就停', '沟槽照片', false, ''),
                dynamicbusiness.v373_step('d7', 10, 'after', '焊缝检测结论合格后回填', '材料、照片和确认人已留下',
                    '未检测或不合格就回填', '缺陷被埋住', '结论不是合格不得回填',
                    '', '', '', '回填确认人', '焊缝未合格不得回填', '回填材料、照片、确认人', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET
                work_content = '动火许可仍有效时，按选定方法检测焊缝。结论只取合格、不合格或需复核，不合格不得回填、不得复产。',
                step_tree_json = $j$%s$j$::jsonb,
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-weld-inspect'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v373_group('prep', 1, '操作前准备'),
                dynamicbusiness.v373_step('n1', 2, 'prep', '确认动火许可仍在有效期内', '许可未过期',
                    '许可过期仍检测', '无许可动火', '许可过期不得检测',
                    '', '', '', '', '许可过期就停', '许可编号', true, ''),
                dynamicbusiness.v373_step('n2', 3, 'prep', '选定检测方法并核对焊缝标识', '方法和焊缝标识与交底一致',
                    '检错焊缝', '缺陷漏检', '标识对不上先停下',
                    '', '', '', '', '标识对不上就停', '方法、焊缝标识', true, ''),
                dynamicbusiness.v373_step('n3', 4, 'prep', '确认检测表面已清理', '表面满足该方法的要求',
                    '表面未清理就检测', '结论无效', '表面不合格不得检测',
                    '', '', '', '', '表面不合格就停', '表面确认', true, ''),
                dynamicbusiness.v373_group('do', 5, '操作步骤'),
                dynamicbusiness.v373_step('n4', 6, 'do', '按选定方法逐条检测', '每条焊缝都有记录',
                    '漏检', '缺陷未发现', '缺一条就补检',
                    '', '', '', '', '方法未按交底就停', '检测过程记录', true, ''),
                dynamicbusiness.v373_group('after', 7, '操作后检查'),
                dynamicbusiness.v373_step('n5', 8, 'after', '给出检测结论', '结论只取合格、不合格或需复核',
                    '含糊结论', '无法决定能否复产', '不写这三档以外的结论',
                    '', '', '', '', '结论不是这三档就停', '检测结论', true, ''),
                dynamicbusiness.v373_step('n6', 9, 'after', '按结论决定能否回填和复产', '不合格或需复核时不得回填、不得复产',
                    '带缺陷复产', '泄漏', '结论不是合格就不得回填、不得复产',
                    '', '', '', '', '结论不是合格就停', '结论和后续限制', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET
                work_content = '按交底布置测点并采集应变。读数超限立即卸压并停工，数据和卸压情况都要留下。',
                step_tree_json = $j$%s$j$::jsonb,
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-stress'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v373_group('prep', 1, '操作前准备'),
                dynamicbusiness.v373_step('s1', 2, 'prep', '核对测点位置和仪器', '测点、仪器与交底一致',
                    '测点装错', '读数不能用', '对不上先停下',
                    '', '', '', '', '测点或仪器不对就停', '测点布置', false, ''),
                dynamicbusiness.v373_step('s2', 3, 'prep', '确认管道当前压力', '压力已记下，未超过交底允许值',
                    '超压仍采集', '管道变形', '已超限先卸压',
                    '', '', '', '', '压力已超限就停并卸压', '压力读数', false, '超限时卸压并撤离'),
                dynamicbusiness.v373_group('do', 4, '操作步骤'),
                dynamicbusiness.v373_step('s3', 5, 'do', '采集轴向和环向应变', '两个方向的读数都已留下',
                    '只采一个方向', '判断不全', '缺一个方向不得下结论',
                    '', '', '', '', '读数超限就停并卸压', '应变读数', false, '超限时卸压并撤离'),
                dynamicbusiness.v373_group('after', 6, '操作后检查'),
                dynamicbusiness.v373_step('s4', 7, 'after', '对照限值写下是否超限', '结论写明未超限或已超限',
                    '超限未写明', '继续升压', '超限必须写明并已卸压',
                    '', '', '', '', '超限未卸压不得结束', '应变结论', false, ''),
                dynamicbusiness.v373_step('s5', 8, 'after', '确认数据和卸压记录已留下', '读数、结论、卸压情况都在',
                    '没有记录就离开', '无法追溯', '缺任一条不得结束',
                    '', '', '', '', '记录不全不得结束', '应变数据和卸压记录', false, '')
            )::text
        ));
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v373_group(text, int, text);
DROP FUNCTION dynamicbusiness.v373_step(text, int, text, text, text, text, text, text, text, text, text, text, text, text, boolean, text);
