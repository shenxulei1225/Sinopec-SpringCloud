-- 江苏、武汉、江汉已点名的作业先落成实例。没有原文的步骤先写合理措施，找到原文后再改。
-- 广东石油没有公布每一份的名称，不按 83 份编造。
-- 已经有公开限值的措施写入步骤详情：防护、监护、隔离、气体限值、应急。

CREATE OR REPLACE FUNCTION dynamicbusiness.v377_merge(p_steps jsonb, p_patch jsonb)
RETURNS jsonb LANGUAGE plpgsql IMMUTABLE AS $$
DECLARE
    i int;
    node jsonb;
    extra jsonb;
    action text;
    acceptance text;
    detail text;
    result jsonb := '[]'::jsonb;
BEGIN
    IF p_steps IS NULL OR jsonb_typeof(p_steps) <> 'array' THEN
        RETURN p_steps;
    END IF;
    FOR i IN 0..jsonb_array_length(p_steps) - 1 LOOP
        node := p_steps -> i;
        extra := p_patch -> COALESCE(node->>'nodeKey', '');
        IF extra IS NOT NULL AND jsonb_typeof(extra) = 'object' THEN
            node := node || extra;
        END IF;
        action := split_part(COALESCE(node->>'stepDescription', ''), '。合格：', 1);
        acceptance := COALESCE(NULLIF(node->>'acceptance', ''), split_part(COALESCE(node->>'stepDescription', ''), '。合格：', 2));
        detail := concat_ws(E'\n',
            CASE WHEN action <> '' THEN '动作：' || action END,
            CASE WHEN acceptance <> '' THEN '合格：' || acceptance END,
            CASE WHEN COALESCE(node->>'hazard', '') <> '' THEN '危险：' || (node->>'hazard') END,
            CASE WHEN COALESCE(node->>'consequence', '') <> '' THEN '后果：' || (node->>'consequence') END,
            CASE WHEN COALESCE(node->>'control', '') <> '' THEN '控制：' || (node->>'control') END,
            CASE WHEN COALESCE(node->>'gasLimit', '') <> '' THEN '气体限值：' || (node->>'gasLimit') END,
            CASE WHEN COALESCE(node->>'isolation', '') <> '' THEN '隔离：' || (node->>'isolation') END,
            CASE WHEN COALESCE(node->>'protection', '') <> '' THEN '防护：' || (node->>'protection') END,
            CASE WHEN COALESCE(node->>'guardianPost', '') <> '' THEN '监护岗位：' || (node->>'guardianPost') END,
            CASE WHEN COALESCE(node->>'stopCondition', '') <> '' THEN '停工：' || (node->>'stopCondition') END,
            CASE WHEN COALESCE(node->>'evidence', '') <> '' THEN '留下：' || (node->>'evidence') END,
            CASE WHEN COALESCE(node->>'emergency', '') <> '' THEN '应急：' || (node->>'emergency') END
        );
        IF COALESCE(node->>'nodeType', '') <> 'GROUP' AND detail <> '' THEN
            node := node || jsonb_build_object('detailDescription', detail, 'acceptance', acceptance);
        END IF;
        result := result || jsonb_build_array(node);
    END LOOP;
    RETURN result;
END $$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v377_group(p_key text, p_order int, p_title text)
RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key, 'order', p_order, 'actionId', '', 'paramSlots', '[]'::jsonb,
        'nodeType', 'GROUP', 'required', true,
        'stepDescription', p_title, 'detailDescription', p_title
    );
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v377_step(
    p_key text, p_order int, p_parent text,
    p_action text, p_acceptance text,
    p_hazard text, p_consequence text, p_control text,
    p_gas text, p_isolation text, p_protection text, p_guardian text,
    p_stop text, p_evidence text, p_emergency text
) RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key, 'order', p_order, 'parentNodeKey', p_parent,
        'actionId', '', 'paramSlots', '[]'::jsonb,
        'nodeType', 'STEP', 'required', true,
        'stepDescription', p_action || '。合格：' || p_acceptance,
        'acceptance', p_acceptance,
        'hazard', p_hazard, 'consequence', p_consequence, 'control', p_control,
        'gasLimit', p_gas, 'isolation', p_isolation,
        'protection', p_protection, 'guardianPost', p_guardian,
        'stopCondition', p_stop, 'evidence', p_evidence, 'emergency', p_emergency,
        'permitRequired', false,
        'detailDescription', concat_ws(E'\n',
            '动作：' || p_action, '合格：' || p_acceptance,
            '危险：' || p_hazard, '后果：' || p_consequence, '控制：' || p_control,
            CASE WHEN p_gas <> '' THEN '气体限值：' || p_gas END,
            CASE WHEN p_isolation <> '' THEN '隔离：' || p_isolation END,
            CASE WHEN p_protection <> '' THEN '防护：' || p_protection END,
            CASE WHEN p_guardian <> '' THEN '监护岗位：' || p_guardian END,
            '停工：' || p_stop, '留下：' || p_evidence,
            CASE WHEN p_emergency <> '' THEN '应急：' || p_emergency END
        )
    );
$$;

DO $$
DECLARE
    rec record;
    v_table text;
    v_root_id bigint;
    v_model_id bigint;
    v_cat_id bigint;
    v_work_id bigint;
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

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-unload'
        $c$, v_table)
        USING '{
          "u1": {"protection":"防静电工作服、防静电鞋","guardianPost":"卸油监护","emergency":"强雷雨时停止接卸，人员撤到安全处"},
          "u3": {"emergency":"液位异常立即关闭卸油阀"},
          "u4": {"isolation":"车辆熄火","protection":"防静电工作服","guardianPost":"卸油监护","emergency":"接地报警不正常不得开盖"},
          "u5": {"protection":"防静电工作服、防静电鞋、防爆工具"},
          "u6": {"protection":"导静电软管","emergency":"出现喷溅立即关闭阀门"},
          "u8": {"guardianPost":"卸油监护","emergency":"到罐容百分之九十五仍进油时，立即关闭进油阀并报告"},
          "u10": {"emergency":"发现渗漏先停止作业再处理"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-pipeline-download'
        $c$, v_table)
        USING '{
          "p1": {"guardianPost":"下载监护","emergency":"流程不一致不得开下载"},
          "p2": {"guardianPost":"操作监护"},
          "p3": {"emergency":"罐根阀未开造成压力升高时，立即停下载"},
          "p5": {"emergency":"误关阀门造成憋压时，立即停下载并报告调度"},
          "p6": {"guardianPost":"站控监视","emergency":"压力突升或水击泄放阀动作时，停止下载，不得快速开关阀门"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-waterway'
        $c$, v_table)
        USING '{
          "s1": {"emergency":"强雷雨暂停船岸作业"},
          "s2": {"protection":"防静电连接","emergency":"软管电气连续性不合格不得输送"},
          "s3": {"emergency":"禁止从舱口直接灌装，发现喷溅立即降速"},
          "s4": {"guardianPost":"船岸监护","emergency":"压力异常或软管异常立即停止"},
          "s6": {"emergency":"码头有油先围控，再离开"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-tank-gauge'
        $c$, v_table)
        USING '{
          "tg2": {"protection":"量具金属部分接地","emergency":"工具不接地不得放入计量口"},
          "tg3": {"protection":"防静电工作服","emergency":"猛拉快提时停止，放慢到规定速度"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-tank-sample'
        $c$, v_table)
        USING '{
          "ts2": {"protection":"采样工具接地、防静电工作服","emergency":"未接地或超速时停止采样"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-gas-switch'
        $c$, v_table)
        USING '{
          "gs1": {"guardianPost":"调控中心","emergency":"未经调度同意不得切换"},
          "gs2": {"guardianPost":"流程监护"},
          "gs5": {"emergency":"压差未降到零点五兆帕以下不得打开球阀"},
          "gs6": {"emergency":"安全截断后原因不明不得复位"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-gas-pig'
        $c$, v_table)
        USING '{
          "gp4": {"protection":"人不站在盲板正面","emergency":"压力不为零不得开盲板，人员撤到侧面"},
          "gp6": {"guardianPost":"清管跟踪","emergency":"失去信号立即报告，按方案暂停"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-gas-vent'
        $c$, v_table)
        USING '{
          "gv1": {"guardianPost":"放空警戒","emergency":"警戒内有人或出现明火，立即关闭并撤离"},
          "gv3": {"emergency":"附近出现火源立即关闭放空"}
        }';

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET step_tree_json = dynamicbusiness.v377_merge(step_tree_json, $1::jsonb),
                update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-gas-drain'
        $c$, v_table)
        USING '{
          "gd1": {"protection":"防静电","guardianPost":"排污警戒"},
          "gd2": {"emergency":"压力未降到一兆帕不得打开排污"},
          "gd3": {"protection":"防静电","emergency":"喷溅失控立即关小排污阀"}
        }';

        v_steps := jsonb_build_array(
            dynamicbusiness.v377_group('prep', 1, '操作前准备'),
            dynamicbusiness.v377_step('gu1', 2, 'prep', '确认介质是液化气或氢，接口与计划一致', '介质和接口匹配',
                '接口不匹配仍连接', '泄漏', '接口不对不得连接',
                '', '', '防静电工作服', '卸气监护', '不匹配就停', '介质和接口核对', '发现泄漏立即停止并撤离'),
            dynamicbusiness.v377_step('gu2', 3, 'prep', '确认场地无明火，接地已接好', '无明火，接地导通',
                '附近有明火或未接地仍卸气', '着火', '有明火或未接地不得卸',
                '', '车辆熄火', '防静电接地', '卸气监护', '不满足就停', '场地确认', '出现明火立即停止'),
            dynamicbusiness.v377_group('do', 4, '操作步骤'),
            dynamicbusiness.v377_step('gu3', 5, 'do', '连接后按交底压力卸气', '压力不超过交底',
                '超压', '泄漏或破裂', '超压就停止',
                '', '', '防静电工作服', '卸气监护', '超压就停', '压力记录', '泄漏时关闭阀门并撤离'),
            dynamicbusiness.v377_group('after', 6, '操作后检查'),
            dynamicbusiness.v377_step('gu4', 7, 'after', '泄压后断开，确认无泄漏', '压力已泄，接口无泄漏',
                '带压断开', '气体喷出', '未泄压不得断开',
                '', '', '防静电工作服', '卸气监护', '未泄压就停', '结束确认', '喷出时人员撤到上风')
        );
        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET name = '卸气作业', work_content = $1, step_tree_json = $2, update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-gas-unload'
        $c$, v_table)
        USING '接卸液化气或氢。这是按江苏石油已点名的作业先建的实例，找到手指口述原文后再改。', v_steps;

        v_steps := jsonb_build_array(
            dynamicbusiness.v377_group('prep', 1, '操作前准备'),
            dynamicbusiness.v377_step('in1', 2, 'prep', '核对到货单据和外观', '单据齐全，包装无破损',
                '单据不符仍入库', '错料进库', '单据或包装不符就单独放开',
                '', '不合格品先不要和合格品放在一起', '', '入库验收', '不符就停', '单据核对', ''),
            dynamicbusiness.v377_group('do', 3, '操作步骤'),
            dynamicbusiness.v377_step('in2', 4, 'do', '按单据清点数量和包装', '数量与单据一致',
                '少点或多点未记', '账实不符', '差额当场记下',
                '', '', '', '入库验收', '点不清就停', '清点记录', ''),
            dynamicbusiness.v377_group('after', 5, '操作后检查'),
            dynamicbusiness.v377_step('in3', 6, 'after', '不合格品隔离并标明', '不合格品离开合格区，标识已贴',
                '不合格混入合格区', '误用', '未隔离不得入库',
                '', '不合格品隔离存放', '', '入库验收', '未隔离就停', '隔离记录', '')
        );
        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET work_content = $1, step_tree_json = $2, update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-inbound-check'
        $c$, v_table)
        USING '按到货单据核对数量和包装。这是按江苏石油已点名的入库检查先建的实例，找到培训内容后再改。', v_steps;

        v_steps := jsonb_build_array(
            dynamicbusiness.v377_group('prep', 1, '操作前准备'),
            dynamicbusiness.v377_step('do1', 2, 'prep', '核对剂种、批号和加入量', '与交底一致',
                '加错剂或加超量', '质量不合格或反应异常', '剂种或加入量不对不得加入',
                '', '', '防护手套、防护眼镜', '加剂监护', '不对就停', '剂种和加入量', '加错剂立即停止，不要继续混入'),
            dynamicbusiness.v377_group('do', 3, '操作步骤'),
            dynamicbusiness.v377_step('do2', 4, 'do', '按交底加入并记下实际加入量', '加入量在交底范围内',
                '未计量就加入', '加多或加少', '没有计量不得结束这一步',
                '', '', '防护手套、防护眼镜', '加剂监护', '无法计量就停', '批号和加入量', '泄漏时停止加入并冲洗接触处'),
            dynamicbusiness.v377_group('after', 5, '操作后检查'),
            dynamicbusiness.v377_step('do3', 6, 'after', '确认加剂点无泄漏', '阀门关闭，无渗漏',
                '泄漏未处理', '药剂外溢', '有泄漏先处理再离开',
                '', '关闭加剂阀门', '防护手套', '加剂监护', '仍泄漏就停', '现场确认', '外溢时先切断来源再清理')
        );
        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET name = '加剂作业', work_content = $1, step_tree_json = $2, update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-dosing'
        $c$, v_table)
        USING '核对剂种和加入量后加入。这是按武汉石化已点名的加剂先建的实例，找到岗位操作法原文后再改。', v_steps;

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
        WHERE tenant_id = rec.tenant_id AND code = 'sw-cat-equip' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_cat_id IS NULL THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                v_root_id, '设备检查', 'sw-cat-equip', 'standard_work', 2, 8, 1, '设备检查',
                'V377', 'V377', false, rec.tenant_id, 'standard_work_root'
            ) RETURNING id INTO v_cat_id;
        END IF;
        UPDATE dynamicbusiness.dynamic_category
        SET name = '设备检查', parent_id = v_root_id, level = 2, sort = 8,
            tree_path = '/' || v_root_id::text || '/' || v_cat_id::text || '/',
            update_time = CURRENT_TIMESTAMP
        WHERE id = v_cat_id;
        INSERT INTO dynamicbusiness.dynamic_model_category_relation (
            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
            model_code, category_code
        )
        SELECT v_model_id, v_cat_id, 'standard_work', 8, 'V377', 'V377', false, rec.tenant_id,
               'MODEL-standard-work', 'sw-cat-equip'
        WHERE NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
            WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
              AND own.model_code = 'MODEL-standard-work' AND own.category_code = 'sw-cat-equip'
        );
        IF to_regclass('dynamicbusiness.' || v_model_link) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code)
                SELECT %s, %s, 'standard_work', 8, 'V377', 'V377', false, %s,
                       'MODEL-standard-work', 'sw-cat-equip'
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.model_code = 'MODEL-standard-work'
                      AND own.category_code = 'sw-cat-equip'
                )
            $c$, v_model_link, v_model_id, v_cat_id, rec.tenant_id, v_model_link);
        END IF;

        v_steps := jsonb_build_array(
            dynamicbusiness.v377_group('prep', 1, '操作前准备'),
            dynamicbusiness.v377_step('m1', 2, 'prep', '确认撬管机已停电并挂牌', '电源断开，挂牌与设备一致',
                '带电检查', '触电', '未停电挂牌不得开盖检查',
                '', '停电挂牌', '绝缘手套', '检查监护', '未挂牌就停', '停电挂牌记录', '发现带电立即停止并拉开电源'),
            dynamicbusiness.v377_group('do', 3, '操作步骤'),
            dynamicbusiness.v377_step('m2', 4, 'do', '检查电机外观、接地和接线', '外壳完好，接地可靠，接线无松动烧蚀',
                '接地断开或接线烧蚀仍运行', '触电或电机损坏', '接地或接线不合格不得送电',
                '', '保持停电', '绝缘手套', '检查监护', '不合格就停', '外观和接地记录', ''),
            dynamicbusiness.v377_step('m3', 5, 'do', '检查绝缘、盘车、异响和防护罩', '绝缘合格，盘车灵活，无异响，防护罩完好',
                '绝缘不合格或防护罩缺失仍运行', '触电或机械伤害', '任一项不合格不得恢复运行',
                '', '保持停电', '防护罩', '检查监护', '不合格就停', '绝缘和盘车记录', '盘车卡死不得强行送电'),
            dynamicbusiness.v377_group('after', 6, '操作后检查'),
            dynamicbusiness.v377_step('m4', 7, 'after', '恢复防护罩，摘牌前与操作人确认', '防护罩装回，摘牌前双方确认',
                '防护罩未装就送电', '机械伤害', '防护罩未装不得摘牌送电',
                '', '确认防护罩装回后再摘牌', '防护罩', '检查监护', '未装好就停', '检查结论', '')
        );
        EXECUTE format($c$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, sort, status,
                work_content, step_tree_json, creator, updater, deleted)
            SELECT $1, 'standard_work', $2, $3, $4, 50, 1, $5, $6, 'V377', 'V377', false
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.%I own
                WHERE own.deleted = false AND own.code = $4
            )
        $c$, v_table, v_table)
        USING rec.tenant_id, v_model_id, '撬管机电机检查', 'standard-work-tong-motor',
            '江汉油田现场例子。报道说有 8 项检查，8 项原文没有公布。这里先按停电、外观接地、绝缘盘车、恢复防护写成实例，找到原表后再改。',
            v_steps;
        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET name = '撬管机电机检查', work_content = $1, step_tree_json = $2, update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code = 'standard-work-tong-motor'
        $c$, v_table)
        USING '江汉油田现场例子。报道说有 8 项检查，8 项原文没有公布。这里先按停电、外观接地、绝缘盘车、恢复防护写成实例，找到原表后再改。',
            v_steps;
        EXECUTE format(
            'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND code = $1 ORDER BY id LIMIT 1',
            v_table
        ) INTO v_work_id USING 'standard-work-tong-motor';
        IF v_work_id IS NOT NULL AND to_regclass('dynamicbusiness.' || v_link) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    category_id, entity_id, entity_model_id, creator, updater, deleted, tenant_id, entity_type_code)
                SELECT %s, %s, %s, 'V377', 'V377', false, %s, 'standard_work'
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.entity_type_code = 'standard_work'
                      AND own.entity_id = %s AND own.category_id = %s
                )
            $c$, v_link, v_cat_id, v_work_id, v_model_id, rec.tenant_id, v_link, v_work_id, v_cat_id);
        END IF;
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v377_step(text, integer, text, text, text, text, text, text, text, text, text, text, text, text, text);
DROP FUNCTION dynamicbusiness.v377_group(text, integer, text);
DROP FUNCTION dynamicbusiness.v377_merge(jsonb, jsonb);
