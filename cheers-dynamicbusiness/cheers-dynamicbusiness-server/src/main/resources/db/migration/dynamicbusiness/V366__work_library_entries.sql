-- 作业库菜单名，以及第一批可选用的标准作业。
-- 作业许可仍是方案办出来的那一张，这里不写许可记录。
-- 已有同编码的标准作业不覆盖。

UPDATE dynamicbusiness.dynamic_entity_type
SET name = '作业库', alias = '作业库', updater = 'V356', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND code = 'standard_work' AND name = '标准作业';

UPDATE dynamicbusiness.tenant_portal_menu
SET title = '作业库', updater = 'V356', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND page_code = 'work-standard-work' AND title = '标准作业';

DO $$
DECLARE
    rec record;
    item record;
    v_model bigint;
    v_category bigint;
    v_entity bigint;
    v_permit bigint;
    v_table text;
    v_category_table text;
    permit_code text;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        SELECT id INTO v_model FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-standard-work' AND deleted = false
        ORDER BY id LIMIT 1;
        SELECT id INTO v_category FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work_root' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_model IS NULL OR v_category IS NULL THEN
            RAISE EXCEPTION '作业库缺少型号或分类，租户 %', rec.tenant_id;
        END IF;

        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        v_category_table := 'dynamic_entity_category_relation_t' || rec.tenant_id::text;

        FOR item IN
            SELECT * FROM (VALUES
                ('standard-work-env-check', '环境检测', '作业前检测现场可燃气体和氧气，记下数值。', 1, ''),
                ('standard-work-run-param', '运行参数', '记录管道压力、流量和温度。', 2, ''),
                ('standard-work-excavate', '开挖', '开挖作业坑，并做好支护和警示。', 3, ''),
                ('standard-work-weld', '焊接', '对管道进行焊接。', 4, 'permit-type-hot-work'),
                ('standard-work-weld-inspect', '焊缝检测', '对焊缝做无损检测。', 5, 'permit-type-hot-work'),
                ('standard-work-stress', '应力检测', '检测管道应力。', 6, ''),
                ('standard-work-lift', '吊装', '吊装管段或设备就位。', 7, 'permit-type-lifting'),
                ('standard-work-confined', '受限空间进入', '进入阀井、罐体或其他有限空间。', 8, 'permit-type-confined'),
                ('standard-work-backfill', '回填恢复', '回填作业坑并恢复地面。', 9, ''),
                ('standard-work-restart', '复产评估', '评估管道能否恢复输送。', 10, ''),
                ('standard-work-aftermath', '后期处置', '清理现场并归档资料。', 11, '')
            ) AS t(code, name, content, sort_no, permit_codes)
        LOOP
            EXECUTE format(
                'SELECT id FROM dynamicbusiness.%I WHERE tenant_id = $1 AND code = $2 AND deleted = false LIMIT 1',
                v_table)
            INTO v_entity
            USING rec.tenant_id, item.code;
            IF v_entity IS NULL THEN
                EXECUTE format($c$
                    INSERT INTO dynamicbusiness.%I (
                        tenant_id, entity_type_code, model_id, name, code, sort, status,
                        work_content, creator, updater, deleted)
                    VALUES ($1, 'standard_work', $2, $3, $4, $5, 1, $6, 'V356', 'V356', false)
                    RETURNING id
                $c$, v_table)
                INTO v_entity
                USING rec.tenant_id, v_model, item.name, item.code, item.sort_no, item.content;
            END IF;

            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    entity_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id)
                SELECT $1, $2, 'standard_work', $3, 'V356', 'V356', false, $4
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.entity_id = $1 AND own.category_id = $2
                )
            $c$, v_category_table, v_category_table)
            USING v_entity, v_category, item.sort_no, rec.tenant_id;

            IF item.permit_codes <> '' THEN
                FOREACH permit_code IN ARRAY string_to_array(item.permit_codes, ',')
                LOOP
                    EXECUTE format(
                        'SELECT id FROM dynamicbusiness.%I WHERE tenant_id = $1 AND code = $2 AND deleted = false LIMIT 1',
                        'ent_permit_type_t' || rec.tenant_id::text)
                    INTO v_permit
                    USING rec.tenant_id, permit_code;
                    IF v_permit IS NULL THEN
                        RAISE EXCEPTION '许可证类型 % 不存在，租户 %', permit_code, rec.tenant_id;
                    END IF;
                    INSERT INTO dynamicbusiness.dynamic_entity_relation (
                        source_entity_id, target_entity_id, relation_type, relation_name, field_code,
                        source_model_code, target_model_code, source_entity_type_code, target_entity_type_code,
                        status, creator, updater, deleted, tenant_id)
                    SELECT v_entity, v_permit, 'ENTITY_REF_MULTI', '需要的许可证类型', 'permit_type_ids',
                           'MODEL-standard-work', 'MODEL-permit-type', 'standard_work', 'permit_type',
                           1, 'V356', 'V356', false, rec.tenant_id
                    WHERE NOT EXISTS (
                        SELECT 1 FROM dynamicbusiness.dynamic_entity_relation own
                        WHERE own.deleted = false AND own.tenant_id = rec.tenant_id
                          AND own.source_entity_id = v_entity AND own.field_code = 'permit_type_ids'
                          AND own.target_entity_id = v_permit
                    );
                END LOOP;
            END IF;
        END LOOP;
    END LOOP;
END $$;
