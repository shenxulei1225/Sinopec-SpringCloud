-- 标准作业的做法写在步骤上。
-- 步骤说明是动作和合格指标。危险、后果、控制、气体限值、隔离、防护、监护岗位、停工、留下的记录、是否要许可、应急分字段存放。
-- 不在许可上再写一份分析。不按管理单位复制。

CREATE OR REPLACE FUNCTION dynamicbusiness.v369_step(
    p_key text, p_order integer,
    p_action text, p_acceptance text,
    p_hazard text, p_consequence text, p_control text,
    p_gas text, p_isolation text, p_protection text, p_guardian text,
    p_stop text, p_evidence text, p_permit boolean, p_emergency text
) RETURNS jsonb
LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key,
        'order', p_order,
        'actionId', '',
        'paramSlots', '[]'::jsonb,
        'nodeType', 'STEP',
        'required', true,
        'stepDescription', p_action || '。合格：' || p_acceptance,
        'acceptance', p_acceptance,
        'hazard', p_hazard,
        'consequence', p_consequence,
        'control', p_control,
        'gasLimit', p_gas,
        'isolation', p_isolation,
        'protection', p_protection,
        'guardianPost', p_guardian,
        'stopCondition', p_stop,
        'evidence', p_evidence,
        'permitRequired', p_permit,
        'emergency', p_emergency,
        'detailDescription', concat_ws(E'\n',
            '危险：' || p_hazard,
            '后果：' || p_consequence,
            '控制：' || p_control,
            CASE WHEN p_gas <> '' THEN '气体限值：' || p_gas END,
            CASE WHEN p_isolation <> '' THEN '隔离：' || p_isolation END,
            CASE WHEN p_protection <> '' THEN '防护：' || p_protection END,
            CASE WHEN p_guardian <> '' THEN '监护岗位：' || p_guardian END,
            '停工：' || p_stop,
            '留下：' || p_evidence,
            CASE WHEN p_permit THEN '许可：这一步要已经批准的许可' ELSE '许可：这一步不要许可' END,
            '应急：' || p_emergency
        )
    );
$$;

DO $$
DECLARE
    rec record;
    v_model bigint;
    v_cat bigint;
    v_work bigint;
    v_permit bigint;
    v_table text;
    v_link text;
    v_permit_table text;
    spec record;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        SELECT id INTO v_model FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-standard-work' AND deleted = false
        ORDER BY id LIMIT 1;
        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        v_link := 'dynamic_category_entity_link_t' || rec.tenant_id::text;
        v_permit_table := 'ent_permit_type_t' || rec.tenant_id::text;

        FOR spec IN
            SELECT * FROM (VALUES
                ('standard-work-env-check', '作业前气体检测', 'sw-cat-env',
                 '作业前测可燃气体和氧含量，确认能不能进入下一步。', NULL::text,
                 jsonb_build_array(
                    dynamicbusiness.v369_step('env-1', 1, '在作业点上风处测可燃气体和氧含量',
                        '可燃气体低于爆炸下限的百分之十，氧含量在百分之十九点五到百分之二十三点五',
                        '可燃气体聚集或缺氧', '闪燃、中毒或窒息', '先通风，检测人站在上风，仪器先做完好检查',
                        '可燃气体＜10%LEL，氧含量 19.5%～23.5%', '', '便携式气体检测仪', '',
                        '任一项超限，或检测仪故障', '气体名称、数值、单位、位置、检测时间、检测人', false,
                        '超限立即撤离，禁止动火和进入'),
                    dynamicbusiness.v369_step('env-2', 2, '把检测结果交给现场负责人确认',
                        '负责人确认数值在限值内，并记下检测人',
                        '未经确认就进入动火或受限空间', '在危险气氛里作业', '没有确认记录不得进入下一步',
                        '', '', '', '现场负责人',
                        '没有检测记录，或数值未确认', '确认人和确认时间', false,
                        '缺记录则重新检测')
                 )),
                ('standard-work-run-param', '运行参数记录', 'sw-cat-run',
                 '记下作业前和作业中的运行参数。', NULL,
                 jsonb_build_array(
                    dynamicbusiness.v369_step('run-1', 1, '作业前抄录压力、温度和流量',
                        '参数名、数值、单位和采集时间都有，并标明是作业前快照',
                        '带压设备状态不清楚就开挖或焊接', '误伤带压管线', '对照运行参数，压力未降到要求不得开挖',
                        '', '能量隔离未完成不得进入开挖', '压力表在检定有效期内', '',
                        '压力、温度超出允许范围', '参数名、数值、单位、采集时间、作业前快照', false,
                        '超范围停止作业并报告'),
                    dynamicbusiness.v369_step('run-2', 2, '作业中按要求再读一次参数',
                        '标明是后续读数，能和作业前快照对照',
                        '工况变化没有被发现', '超压或泄漏扩大', '读数偏离快照时暂停',
                        '', '', '', '',
                        '后续读数明显偏离作业前快照', '参数名、数值、单位、采集时间、后续读数', false,
                        '偏离时停止并复核隔离')
                 )),
                ('standard-work-excavate', '管沟开挖', 'sw-cat-excavate',
                 '按确认过的位置开挖，并留下深度和照片。', NULL,
                 jsonb_build_array(
                    dynamicbusiness.v369_step('dig-1', 1, '核对地下管线和开挖边界',
                        '开挖范围与交底一致，邻近管线已标出',
                        '挖到未知管线或电缆', '管线破损、触电', '先看交底和运行参数，边界用标志标出',
                        '', '邻近带压管线先隔离', '安全帽、防砸鞋', '现场负责人',
                        '位置与交底不符，或标志不清', '交底确认', false,
                        '挖到不明物立即停手'),
                    dynamicbusiness.v369_step('dig-2', 2, '开挖并测量深度',
                        '深度和照片或尺寸说明都有',
                        '坍塌、积水', '人员掩埋', '放坡或支护，沟内不堆土',
                        '', '', '安全帽', '沟上监护',
                        '出现裂缝、塌方、积水或挖到管线', '深度、照片或尺寸说明', false,
                        '人员先撤出沟槽')
                 )),
                ('standard-work-weld', '管道焊接', 'sw-cat-weld',
                 '在动火许可已经批准后焊接，并留下焊工和焊接参数。', 'permit-type-hot-work',
                 jsonb_build_array(
                    dynamicbusiness.v369_step('weld-1', 1, '确认动火许可已经批准，并点名焊工',
                        '许可状态是已许可，焊工有覆盖焊接且未过期的证书',
                        '无许可动火，或无证施焊', '火灾、焊缝不合格', '许可和焊工资质都核对通过才开焊',
                        '', '动火点上下游按方案隔离', '防火服、护目镜、灭火器', '动火监护人',
                        '许可未批准，或焊工证书无效', '许可编号、焊工人员编号', true,
                        '无许可立即停止动火'),
                    dynamicbusiness.v369_step('weld-2', 2, '焊接并记录电流、电压或现场视频',
                        '电流、电压至少有一项，或者有一段现场视频',
                        '火花飞溅、可燃气体超限', '火灾、烧伤', '清除可燃物，气体检测仍在限值内，监护人不离开',
                        '动火期间可燃气体仍＜10%LEL', '可燃物已清理，盲板或阀门隔离有效', '焊接面罩、手套、灭火器', '动火监护人',
                        '气体超限、监护人离开、或灭火器不在现场', '电流或电压，或现场视频', true,
                        '先灭火再撤离')
                 )),
                ('standard-work-weld-inspect', '焊缝无损检测', 'sw-cat-weld-inspect',
                 '在动火许可有效时检测焊缝，并给出结论。', 'permit-type-hot-work',
                 jsonb_build_array(
                    dynamicbusiness.v369_step('ndt-1', 1, '按选定方法检测焊缝',
                        '方法、缺陷位置和结论都有，结论只取合格、不合格、需复核',
                        '漏检或结论含糊', '带缺陷复产', '检测人与焊工不是同一人',
                        '', '', '按检测方法佩戴防护', '',
                        '许可未批准，或结论不在规定取值内', '方法、缺陷位置、结论、报告文件', true,
                        '不合格不得复产，在同一张许可里安排返修和复检')
                 )),
                ('standard-work-stress', '管道应力检测', 'sw-cat-stress',
                 '在测点采集轴向或环向应变。', NULL,
                 jsonb_build_array(
                    dynamicbusiness.v369_step('stress-1', 1, '布置测点并采集应变',
                        '测点、轴向应变或环向应变、采集时间都有',
                        '应变超出允许值仍继续加载', '焊缝或管体开裂', '超限立即卸压',
                        '', '', '', '',
                        '应变超出允许值，或测点脱落', '测点、轴向应变或环向应变、采集时间', false,
                        '卸压并撤离')
                 )),
                ('standard-work-lift', '吊装就位', 'sw-cat-lift',
                 '在吊装许可已经批准后吊装。', 'permit-type-lifting',
                 jsonb_build_array(
                    dynamicbusiness.v369_step('lift-1', 1, '确认吊装许可、吊具和警戒',
                        '许可已批准，吊具检查完好，警戒区内无无关人员',
                        '吊具失效、人员进入吊臂下方', '物体打击、倾覆', '警戒区隔离，司索和指挥分开',
                        '', '吊装区域隔离', '安全帽、反光衣', '吊装指挥',
                        '许可未批准、风力超限、或人员进入吊臂下', '许可编号、吊具检查', true,
                        '立即停止起吊，人员撤出'),
                    dynamicbusiness.v369_step('lift-2', 2, '试吊后再正式吊装就位',
                        '试吊离地后静止检查，无异常才继续',
                        '偏载、碰撞', '设备损坏、人员伤害', '试吊高度不超过规定，指挥信号明确',
                        '', '', '安全帽', '吊装指挥',
                        '试吊出现异响、倾斜或指挥中断', '试吊检查结果', true,
                        '放下重物再检查')
                 )),
                ('standard-work-confined', '受限空间作业', 'sw-cat-confined',
                 '在受限空间许可已经批准、气体合格后进入。', 'permit-type-confined',
                 jsonb_build_array(
                    dynamicbusiness.v369_step('conf-1', 1, '确认许可和气体检测合格',
                        '许可已批准，气体在限值内',
                        '缺氧、有毒或可燃气体', '窒息、中毒、闪燃', '先通风再检测，入口处设监护',
                        '氧含量 19.5%～23.5%，有毒有害气体低于接触限值，可燃气体＜10%LEL',
                        '与运行系统隔离并上锁', '呼吸防护按检测结果配备', '入口监护人',
                        '许可未批准、气体超限、或没有入口监护', '许可编号、气体检测记录', true,
                        '禁止进入，已进入者立即撤出'),
                    dynamicbusiness.v369_step('conf-2', 2, '在监护下进入并作业',
                        '监护人始终在入口，作业人与监护能联络',
                        '监护离开、通风中断', '作业人无法撤出', '连续通风，定时复测气体',
                        '作业中复测仍在限值内', '隔离未解除', '按气体结果佩戴防护', '入口监护人',
                        '监护人离开、联络中断或气体变坏', '进入和撤出时间', true,
                        '监护人不得进入施救，按应急叫人')
                 )),
                ('standard-work-backfill', '沟槽回填恢复', 'sw-cat-backfill',
                 '焊缝合格后回填，留下材料、照片和确认人。', NULL,
                 jsonb_build_array(
                    dynamicbusiness.v369_step('fill-1', 1, '确认焊缝检测结论为合格后再回填',
                        '已有合格的焊缝检测，材料、照片和确认人都有',
                        '未检或不合格就回填', '缺陷被掩埋', '没有合格结论不得回填',
                        '', '', '安全帽', '现场确认人',
                        '没有合格的焊缝检测结论', '材料、照片、确认人', false,
                        '停止回填，先完成检测')
                 )),
                ('standard-work-restart', '复产条件评估', 'sw-cat-restart',
                 '对照焊缝和回填，给出能否复产。', NULL,
                 jsonb_build_array(
                    dynamicbusiness.v369_step('restart-1', 1, '核对焊缝检测和回填后再下结论',
                        '结论只取具备或不具备。写成具备时，合格焊缝检测和回填恢复都已存在',
                        '缺记录仍判定具备', '带缺陷或未回填就复产', '缺任一条只能写成不具备',
                        '', '', '', '现场负责人',
                        '要写成具备但焊缝或回填缺失', '结论', false,
                        '不具备则不得复产')
                 )),
                ('standard-work-aftermath', '后期处置', 'sw-cat-aftermath',
                 '记下后期事项和结果。', NULL,
                 jsonb_build_array(
                    dynamicbusiness.v369_step('after-1', 1, '列出后期事项并写下结果',
                        '事项和结果都有',
                        '事项未关闭就结案', '隐患遗留', '未完成的事项不能结案',
                        '', '', '', '',
                        '还有事项没有结果', '事项、结果', false,
                        '继续处置，不结案')
                 ))
            ) AS t(code, name, category_code, content, permit_code, steps)
        LOOP
            EXECUTE format(
                'UPDATE dynamicbusiness.%I SET deleted = false, name = $1, work_content = $2, step_tree_json = $3, model_id = $4, status = 1, update_time = CURRENT_TIMESTAMP WHERE code = $5',
                v_table
            ) USING spec.name, spec.content, spec.steps, v_model, spec.code;

            EXECUTE format('SELECT id FROM dynamicbusiness.%I WHERE code = $1 AND deleted = false ORDER BY id LIMIT 1', v_table)
                INTO v_work USING spec.code;

            SELECT id INTO v_cat FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = spec.category_code AND deleted = false
            ORDER BY id LIMIT 1;

            IF v_work IS NOT NULL AND v_cat IS NOT NULL AND to_regclass('dynamicbusiness.' || v_link) IS NOT NULL THEN
                EXECUTE format($c$
                    INSERT INTO dynamicbusiness.%I (
                        category_id, entity_id, entity_model_id, creator, updater, deleted, tenant_id, entity_type_code)
                    SELECT %s, %s, %s, 'V369', 'V369', false, %s, 'standard_work'
                    WHERE NOT EXISTS (
                        SELECT 1 FROM dynamicbusiness.%I own
                        WHERE own.deleted = false AND own.entity_id = %s AND own.category_id = %s
                    )
                $c$, v_link, v_cat, v_work, v_model, rec.tenant_id, v_link, v_work, v_cat);
            END IF;

            IF spec.permit_code IS NOT NULL AND v_work IS NOT NULL
               AND to_regclass('dynamicbusiness.' || v_permit_table) IS NOT NULL THEN
                EXECUTE format(
                    'SELECT id FROM dynamicbusiness.%I WHERE code = $1 AND deleted = false ORDER BY id LIMIT 1',
                    v_permit_table
                ) INTO v_permit USING spec.permit_code;
                IF v_permit IS NOT NULL AND NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_entity_relation own
                    WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                      AND own.source_entity_type_code = 'standard_work'
                      AND own.source_entity_id = v_work
                      AND own.field_code = 'permit_type_ids'
                      AND own.target_entity_id = v_permit
                ) THEN
                    INSERT INTO dynamicbusiness.dynamic_entity_relation (
                        source_entity_id, target_entity_id, relation_type, field_code,
                        source_model_code, target_model_code,
                        source_entity_type_code, target_entity_type_code,
                        creator, updater, deleted, tenant_id, status
                    ) VALUES (
                        v_work, v_permit, 'ENTITY_REF_MULTI', 'permit_type_ids',
                        'MODEL-standard-work', 'MODEL-permit-type',
                        'standard_work', 'permit_type',
                        'V369', 'V369', false, rec.tenant_id, 1
                    );
                END IF;
            END IF;
        END LOOP;
    END LOOP;
END $$;

UPDATE dynamicbusiness.dynamic_operation
SET criteria = (
        SELECT COALESCE(jsonb_agg(elem), '[]'::jsonb)
        FROM jsonb_array_elements(criteria) elem
        WHERE elem->>'rule' IS DISTINCT FROM 'jsa_ready'
    ),
    update_time = CURRENT_TIMESTAMP
WHERE entity_type_code = 'work_permit'
  AND criteria::text LIKE '%jsa_ready%';

DROP FUNCTION dynamicbusiness.v369_step(
    text, integer, text, text, text, text, text, text, text, text, text, text, text, boolean, text
);
