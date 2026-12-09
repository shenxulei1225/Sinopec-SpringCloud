-- 标准作业库一条是一项能单独派下去的作业。
-- 步骤分成操作前准备、操作步骤、操作后检查。
-- 气体检测、运行参数、回填、复产、后期处置写进所属作业的步骤，不再各占一条，也不再单独做大类。
-- 不按管理单位复制。不新增字段。

CREATE OR REPLACE FUNCTION dynamicbusiness.v371_group(p_key text, p_order int, p_title text)
RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key,
        'order', p_order,
        'actionId', '',
        'paramSlots', '[]'::jsonb,
        'nodeType', 'GROUP',
        'required', true,
        'stepDescription', p_title,
        'detailDescription', p_title
    );
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v371_step(
    p_key text, p_order int, p_parent text,
    p_action text, p_acceptance text,
    p_hazard text, p_consequence text, p_control text,
    p_gas text, p_isolation text, p_protection text, p_guardian text,
    p_stop text, p_evidence text, p_permit boolean, p_emergency text
) RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object(
        'nodeKey', p_key,
        'order', p_order,
        'parentNodeKey', p_parent,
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
            '动作：' || p_action,
            '合格：' || p_acceptance,
            '危险：' || p_hazard,
            '后果：' || p_consequence,
            '控制：' || p_control,
            CASE WHEN p_gas <> '' THEN '气体限值：' || p_gas END,
            CASE WHEN p_isolation <> '' THEN '隔离：' || p_isolation END,
            CASE WHEN p_protection <> '' THEN '防护：' || p_protection END,
            CASE WHEN p_guardian <> '' THEN '监护岗位：' || p_guardian END,
            '停工：' || p_stop,
            '留下：' || p_evidence,
            '要许可：' || CASE WHEN p_permit THEN '是' ELSE '否' END,
            CASE WHEN p_emergency <> '' THEN '应急：' || p_emergency END
        )
    );
$$;

DO $$
DECLARE
    rec record;
    v_root_id bigint;
    v_model_id bigint;
    v_cat_id bigint;
    v_work_id bigint;
    v_table text;
    link_table text;
    model_link_table text;
BEGIN
    FOR rec IN
        SELECT id AS tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        SELECT id INTO v_root_id FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work_root' AND deleted = false
        ORDER BY id LIMIT 1;
        SELECT id INTO v_model_id FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-standard-work' AND deleted = false
        ORDER BY id LIMIT 1;

        UPDATE dynamicbusiness.dynamic_category
        SET deleted = true, update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND deleted = false
          AND code IN (
              'sw-cat-env', 'sw-cat-run', 'sw-cat-weld-inspect', 'sw-cat-stress',
              'sw-cat-backfill', 'sw-cat-restart', 'sw-cat-aftermath'
          );
        UPDATE dynamicbusiness.dynamic_model_category_relation
        SET deleted = true, update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND deleted = false
          AND model_code = 'MODEL-standard-work'
          AND category_code IN (
              'sw-cat-env', 'sw-cat-run', 'sw-cat-weld-inspect', 'sw-cat-stress',
              'sw-cat-backfill', 'sw-cat-restart', 'sw-cat-aftermath'
          );
        model_link_table := 'dynamic_model_category_relation_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || model_link_table) IS NOT NULL THEN
            EXECUTE format($c$
                UPDATE dynamicbusiness.%I
                SET deleted = true, update_time = CURRENT_TIMESTAMP
                WHERE deleted = false AND model_code = 'MODEL-standard-work'
                  AND category_code IN (
                      'sw-cat-env', 'sw-cat-run', 'sw-cat-weld-inspect', 'sw-cat-stress',
                      'sw-cat-backfill', 'sw-cat-restart', 'sw-cat-aftermath'
                  )
            $c$, model_link_table);
        END IF;

        IF v_root_id IS NOT NULL THEN
            SELECT id INTO v_cat_id FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'sw-cat-inspect' AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_cat_id IS NULL THEN
                INSERT INTO dynamicbusiness.dynamic_category (
                    parent_id, name, code, category_type_code, level, sort, status, description,
                    creator, updater, deleted, tenant_id, parent_code, tree_path
                ) VALUES (
                    v_root_id, '检测', 'sw-cat-inspect', 'standard_work', 2, 5, 1, '检测',
                    'V371', 'V371', false, rec.tenant_id, 'standard_work_root', NULL
                ) RETURNING id INTO v_cat_id;
            END IF;
            UPDATE dynamicbusiness.dynamic_category
            SET name = '检测', parent_id = v_root_id, level = 2, sort = 5,
                tree_path = '/' || v_root_id::text || '/' || v_cat_id::text || '/',
                update_time = CURRENT_TIMESTAMP
            WHERE id = v_cat_id;
            IF v_model_id IS NOT NULL THEN
                INSERT INTO dynamicbusiness.dynamic_model_category_relation (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code
                )
                SELECT v_model_id, v_cat_id, 'standard_work', 5, 'V371', 'V371', false, rec.tenant_id,
                       'MODEL-standard-work', 'sw-cat-inspect'
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
                    WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                      AND own.model_code = 'MODEL-standard-work' AND own.category_code = 'sw-cat-inspect'
                );
                IF to_regclass('dynamicbusiness.' || model_link_table) IS NOT NULL THEN
                    EXECUTE format($c$
                        INSERT INTO dynamicbusiness.%I (
                            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                            model_code, category_code)
                        SELECT %s, %s, 'standard_work', 5, 'V371', 'V371', false, %s,
                               'MODEL-standard-work', 'sw-cat-inspect'
                        WHERE NOT EXISTS (
                            SELECT 1 FROM dynamicbusiness.%I own
                            WHERE own.deleted = false AND own.model_code = 'MODEL-standard-work'
                              AND own.category_code = 'sw-cat-inspect'
                        )
                    $c$, model_link_table, v_model_id, v_cat_id, rec.tenant_id, model_link_table);
                END IF;
            END IF;
        END IF;

        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I
            SET deleted = true, update_time = CURRENT_TIMESTAMP
            WHERE deleted = false AND code IN (
                'standard-work-env-check', 'standard-work-run-param', 'standard-work-backfill',
                'standard-work-restart', 'standard-work-aftermath'
            )
        $c$, v_table);

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET name = '管沟开挖',
                work_content = '核对地下管线后开挖。焊缝检测合格后，按交底回填并留下确认。',
                step_tree_json = $j$%s$j$::jsonb, deleted = false, update_time = CURRENT_TIMESTAMP
            WHERE code = 'standard-work-excavate'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v371_group('prep', 1, '操作前准备'),
                dynamicbusiness.v371_step('dig-prep-1', 2, 'prep', '核对地下管线', '位置和交底一致',
                    '挖到带压管或电缆', '泄漏或触电', '先核对交底，再开挖',
                    '', '', '', '', '位置对不上就停', '管线核对记录', false, ''),
                dynamicbusiness.v371_step('dig-prep-2', 3, 'prep', '抄作业前压力、温度和流量', '三个数都已记下',
                    '带压开挖', '泄漏', '压力未降到交底要求就不开挖',
                    '', '确认隔离有效', '', '', '压力未降到要求就停', '运行参数快照', false, ''),
                dynamicbusiness.v371_group('do', 4, '操作步骤'),
                dynamicbusiness.v371_step('dig-do-1', 5, 'do', '按交底开挖并量深度', '深度和宽度达到交底',
                    '边坡塌方', '人员掩埋', '按交底放坡，沟边不堆土',
                    '', '', '安全帽', '', '边坡不稳就停', '深度照片', false, '塌方时撤出人员'),
                dynamicbusiness.v371_group('after', 6, '操作后检查'),
                dynamicbusiness.v371_step('dig-after-1', 7, 'after', '确认沟槽稳定', '边坡无塌方',
                    '沟槽失稳', '人员掩埋', '人员离开不稳定边坡',
                    '', '', '', '', '边坡开裂就停', '沟槽照片', false, ''),
                dynamicbusiness.v371_step('dig-after-2', 8, 'after', '焊缝检测结论合格后回填', '材料、照片和确认人已留下',
                    '未检测就回填', '缺陷被埋住', '结论不是合格就不得回填',
                    '', '', '', '回填确认人', '焊缝未合格不得回填', '回填材料、照片、确认人', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET name = '管道焊接',
                work_content = '动火许可批准后焊接管道。动手前确认气体和隔离。',
                step_tree_json = $j$%s$j$::jsonb, deleted = false, update_time = CURRENT_TIMESTAMP
            WHERE code = 'standard-work-weld'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v371_group('prep', 1, '操作前准备'),
                dynamicbusiness.v371_step('weld-prep-1', 2, 'prep', '确认压力已降到交底，隔离有效', '压力符合交底，隔离已上锁',
                    '带压动火', '着火', '未隔离不得动火',
                    '', '隔离并上锁', '', '', '隔离无效就停', '隔离确认', true, ''),
                dynamicbusiness.v371_step('weld-prep-2', 3, 'prep', '测可燃气体和氧含量', '可燃气体低于爆炸下限百分之十，氧含量百分之十九点五到百分之二十三点五',
                    '可燃气体聚集', '爆炸', '超限先通风，不得动火',
                    '可燃气体低于爆炸下限百分之十；氧含量百分之十九点五到百分之二十三点五', '', '', '',
                    '任一项超限就停', '气体检测记录', true, '超限立即撤离'),
                dynamicbusiness.v371_step('weld-prep-3', 4, 'prep', '确认动火许可已批准，并点名焊工', '许可为已许可，焊工已点名',
                    '无证动火', '着火', '没有已批准的动火许可不得施焊',
                    '', '', '焊工防护', '动火监护', '许可未批准就停', '许可编号、焊工姓名', true, ''),
                dynamicbusiness.v371_group('do', 5, '操作步骤'),
                dynamicbusiness.v371_step('weld-do-1', 6, 'do', '清理可燃物后施焊', '电流、电压或整段视频已留下',
                    '焊渣引燃可燃物', '着火', '先清可燃物，监护在场',
                    '', '', '焊工防护', '动火监护', '监护离开或气体超限就停', '焊接参数或视频', true, '着火时停止并灭火'),
                dynamicbusiness.v371_group('after', 7, '操作后检查'),
                dynamicbusiness.v371_step('weld-after-1', 8, 'after', '确认现场无余火，气体仍在限值内', '无余火，气体仍合格',
                    '余火复燃', '着火', '熄火后复查气体',
                    '可燃气体低于爆炸下限百分之十', '', '', '动火监护', '仍有余火或气体超限就不得离开', '复查记录', true, ''),
                dynamicbusiness.v371_step('weld-after-2', 9, 'after', '外观完成并交给焊缝检测', '焊缝外观完成',
                    '未检测就复产', '缺陷泄漏', '结论未出不得复产',
                    '', '', '', '', '外观未完成不得移交', '外观记录', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET name = '焊缝无损检测',
                work_content = '动火许可仍有效时检测焊缝。结论只取合格、不合格或需复核。',
                step_tree_json = $j$%s$j$::jsonb, deleted = false, update_time = CURRENT_TIMESTAMP
            WHERE code = 'standard-work-weld-inspect'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v371_group('prep', 1, '操作前准备'),
                dynamicbusiness.v371_step('ndt-prep-1', 2, 'prep', '确认动火许可仍在有效期内，并选定检测方法', '许可未过期，方法已选定',
                    '许可过期仍检测', '无许可动火', '许可过期不得检测',
                    '', '', '', '', '许可过期就停', '许可编号、检测方法', true, ''),
                dynamicbusiness.v371_group('do', 3, '操作步骤'),
                dynamicbusiness.v371_step('ndt-do-1', 4, 'do', '按选定方法检测焊缝', '结论只取合格、不合格或需复核',
                    '漏检', '缺陷未发现', '按选定方法逐条检测',
                    '', '', '', '', '方法未选定就停', '检测结论', true, ''),
                dynamicbusiness.v371_group('after', 5, '操作后检查'),
                dynamicbusiness.v371_step('ndt-after-1', 6, 'after', '按结论决定能否回填和复产', '不合格或需复核时不得回填、不得复产',
                    '带缺陷复产', '泄漏', '结论不是合格就不得回填、不得复产',
                    '', '', '', '', '结论不是合格就停', '检测结论', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET name = '管道应力检测',
                work_content = '在已布置的测点采集应变。超限立即卸压并停工。',
                step_tree_json = $j$%s$j$::jsonb, deleted = false, update_time = CURRENT_TIMESTAMP
            WHERE code = 'standard-work-stress'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v371_group('prep', 1, '操作前准备'),
                dynamicbusiness.v371_step('stress-prep-1', 2, 'prep', '按交底布置测点并安装仪器', '测点位置和交底一致',
                    '测点装错', '读数不能用', '先核对测点再采集',
                    '', '', '', '', '测点对不上就停', '测点布置', false, ''),
                dynamicbusiness.v371_group('do', 3, '操作步骤'),
                dynamicbusiness.v371_step('stress-do-1', 4, 'do', '采集轴向或环向应变', '读数已留下',
                    '超限仍继续升压', '管道变形', '超限立即卸压',
                    '', '', '', '', '读数超限就停并卸压', '应变读数', false, '超限时卸压并撤离'),
                dynamicbusiness.v371_group('after', 5, '操作后检查'),
                dynamicbusiness.v371_step('stress-after-1', 6, 'after', '确认数据已留下，超限时确认已卸压', '数据已留，超限已卸压',
                    '超限未卸压', '管道损坏', '未卸压不得离开',
                    '', '', '', '', '未卸压不得结束', '应变数据和卸压记录', false, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET name = '吊装就位',
                work_content = '吊装许可批准后，把设备吊到指定位置。',
                step_tree_json = $j$%s$j$::jsonb, deleted = false, update_time = CURRENT_TIMESTAMP
            WHERE code = 'standard-work-lift'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v371_group('prep', 1, '操作前准备'),
                dynamicbusiness.v371_step('lift-prep-1', 2, 'prep', '确认吊装许可已批准，吊具额定大于载荷，警戒区内无无关人员', '许可为已许可，吊具和警戒已确认',
                    '超载或人员进入警戒区', '吊物坠落伤人', '未清场不得起吊',
                    '', '', '安全帽', '吊装指挥', '许可未批准或警戒未清就停', '许可编号、吊具确认', true, ''),
                dynamicbusiness.v371_group('do', 3, '操作步骤'),
                dynamicbusiness.v371_step('lift-do-1', 4, 'do', '先试吊，再正式起吊', '试吊无异常后才正式起吊',
                    '试吊异常仍起吊', '吊物坠落', '试吊异常立即停止',
                    '', '', '安全帽', '吊装指挥', '试吊异常就停', '试吊记录', true, '异常时停止并撤离'),
                dynamicbusiness.v371_group('after', 5, '操作后检查'),
                dynamicbusiness.v371_step('lift-after-1', 6, 'after', '就位并固定，解除警戒', '固定完成，人员不在吊臂下',
                    '未固定就撤警戒', '吊物滑落', '固定完成前不解除警戒',
                    '', '', '', '吊装指挥', '未固定不得解除警戒', '就位确认', true, '')
            )::text
        ));

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I SET name = '受限空间作业',
                work_content = '受限空间许可批准且气体合格后，在监护下进入。',
                step_tree_json = $j$%s$j$::jsonb, deleted = false, update_time = CURRENT_TIMESTAMP
            WHERE code = 'standard-work-confined'
        $c$, v_table, (
            SELECT jsonb_build_array(
                dynamicbusiness.v371_group('prep', 1, '操作前准备'),
                dynamicbusiness.v371_step('conf-prep-1', 2, 'prep', '确认受限空间许可已批准，隔离已上锁', '许可为已许可，隔离已上锁',
                    '未隔离进入', '中毒或窒息', '未上锁不得进入',
                    '', '隔离并上锁', '', '', '隔离未上锁就停', '许可编号、隔离确认', true, ''),
                dynamicbusiness.v371_step('conf-prep-2', 3, 'prep', '测可燃气体、氧含量和毒害气体', '可燃气体低于爆炸下限百分之十，氧含量百分之十九点五到百分之二十三点五，毒害气体低于限值',
                    '气体不合格仍进入', '中毒或爆炸', '超限先通风，不得进入',
                    '可燃气体低于爆炸下限百分之十；氧含量百分之十九点五到百分之二十三点五；毒害气体低于限值', '', '', '',
                    '任一项超限不得进入', '气体检测记录', true, '超限立即撤离'),
                dynamicbusiness.v371_step('conf-prep-3', 4, 'prep', '在入口设置监护', '监护岗位有人',
                    '无人监护进入', '遇险无法施救', '没有监护不得进入',
                    '', '', '', '入口监护', '监护不在岗就停', '监护岗位', true, ''),
                dynamicbusiness.v371_group('do', 5, '操作步骤'),
                dynamicbusiness.v371_step('conf-do-1', 6, 'do', '在监护下进入并作业', '全程有人监护',
                    '监护离开后继续作业', '遇险无法施救', '监护离开立即撤出',
                    '', '保持隔离', '呼吸防护', '入口监护', '监护离开就停', '进出人员名单', true, '遇险时按应急撤出'),
                dynamicbusiness.v371_group('after', 7, '操作后检查'),
                dynamicbusiness.v371_step('conf-after-1', 8, 'after', '人员全部撤出并清点，确认隔离状态', '人数一致，隔离状态已确认',
                    '有人留在空间内', '中毒', '人数不一致不得离开',
                    '', '', '', '入口监护', '人数不一致就停', '撤出清点', true, '')
            )::text
        ));

        link_table := 'dynamic_category_entity_link_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || link_table) IS NOT NULL THEN
            EXECUTE format($c$
                UPDATE dynamicbusiness.%I link
                SET deleted = true, update_time = CURRENT_TIMESTAMP
                WHERE link.deleted = false AND link.entity_type_code = 'standard_work'
                  AND link.entity_id IN (
                      SELECT id FROM dynamicbusiness.%I
                      WHERE code IN (
                          'standard-work-env-check', 'standard-work-run-param', 'standard-work-backfill',
                          'standard-work-restart', 'standard-work-aftermath'
                      )
                  )
            $c$, link_table, v_table);
            EXECUTE format($c$
                UPDATE dynamicbusiness.%I link
                SET deleted = true, update_time = CURRENT_TIMESTAMP
                FROM dynamicbusiness.dynamic_category cat
                WHERE link.deleted = false AND link.entity_type_code = 'standard_work'
                  AND link.category_id = cat.id
                  AND cat.code IN ('sw-cat-weld-inspect', 'sw-cat-stress')
                  AND link.entity_id IN (
                      SELECT id FROM dynamicbusiness.%I
                      WHERE code IN ('standard-work-weld-inspect', 'standard-work-stress')
                  )
            $c$, link_table, v_table);
            SELECT id INTO v_cat_id FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'sw-cat-inspect' AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_cat_id IS NOT NULL AND v_model_id IS NOT NULL THEN
                FOR v_work_id IN
                    EXECUTE format(
                        'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND code IN (%L, %L)',
                        v_table, 'standard-work-weld-inspect', 'standard-work-stress'
                    )
                LOOP
                    EXECUTE format($c$
                        INSERT INTO dynamicbusiness.%I (
                            category_id, entity_id, entity_model_id, creator, updater, deleted, tenant_id, entity_type_code
                        )
                        SELECT %s, %s, %s, 'V371', 'V371', false, %s, 'standard_work'
                        WHERE NOT EXISTS (
                            SELECT 1 FROM dynamicbusiness.%I own
                            WHERE own.deleted = false AND own.entity_type_code = 'standard_work'
                              AND own.entity_id = %s AND own.category_id = %s
                        )
                    $c$, link_table, v_cat_id, v_work_id, v_model_id, rec.tenant_id, link_table, v_work_id, v_cat_id);
                END LOOP;
            END IF;
        END IF;
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v371_group(text, int, text);
DROP FUNCTION dynamicbusiness.v371_step(text, int, text, text, text, text, text, text, text, text, text, text, text, text, boolean, text);
