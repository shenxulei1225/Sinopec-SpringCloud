-- 动火票面：作业许可补票面字段；许可证类型拆成特级、一级、二级。
-- 管什么：字段写入 work_permit；动火等级写在 permit_type；提交/开工/关闭加上动火门槛。
-- 不管什么：不另建动火目录；不在打开页面补字段；审批意见仍在流程里。
-- 禁止：ensure；读路径猜默认身份。

SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v467_field(
    p_tenant bigint, p_code text, p_name text, p_type text, p_provider text, p_options text
) RETURNS bigint
LANGUAGE plpgsql
AS $$
DECLARE
    v_id bigint;
    v_src bigint;
BEGIN
    SELECT id INTO v_id
    FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND code = p_code AND deleted = false
    ORDER BY id LIMIT 1;
    IF v_id IS NOT NULL THEN
        UPDATE dynamicbusiness.dynamic_field
        SET name = p_name, type = p_type, description = p_name,
            provider_code = COALESCE(p_provider, provider_code),
            options = COALESCE(p_options, options),
            updater = 'V467', update_time = CURRENT_TIMESTAMP
        WHERE id = v_id;
        RETURN v_id;
    END IF;
    SELECT id INTO v_src
    FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND deleted = false
    ORDER BY id LIMIT 1;
    IF v_src IS NULL THEN
        RETURN NULL;
    END IF;
    CREATE TEMP TABLE v467_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v467_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code, name = p_name, type = p_type, description = p_name,
        provider_code = p_provider, options = p_options,
        creator = 'V467', updater = 'V467',
        create_time = CURRENT_TIMESTAMP, update_time = CURRENT_TIMESTAMP,
        deleted = false, tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v467_field;
    SELECT id INTO v_id FROM v467_field;
    DROP TABLE v467_field;
    RETURN v_id;
END;
$$;

DO $$
DECLARE
    rec record;
    field_row record;
    seed record;
    v_field bigint;
    v_table text;
    v_model bigint;
    v_category bigint;
    v_entity bigint;
    risk_options text := '[{"label":"触电","value":"触电"},{"label":"火灾","value":"火灾"},{"label":"高处坠落","value":"高处坠落"},{"label":"爆炸","value":"爆炸"},{"label":"中毒窒息","value":"中毒窒息"},{"label":"其他伤害","value":"其他伤害"}]';
    site_ok_options text := '[{"label":"可动火","value":"可动火"},{"label":"不可动火","value":"不可动火"}]';
    evacuate_options text := '[{"label":"可撤离","value":"可撤离"},{"label":"不可撤离","value":"不可撤离"}]';
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code IN ('work_permit', 'permit_type')
    LOOP
        v_table := 'ent_work_permit_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NOT NULL THEN
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS work_unit_name varchar(255)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS work_unit_leader varchar(128)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS site_safety_officer varchar(128)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_location varchar(255)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_method varchar(128)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_matter text', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_plan_start timestamp', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_plan_end timestamp', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_operator_id bigint', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS gas_tester_id bigint', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS fire_assist_id bigint', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_risks jsonb', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_other_harm varchar(255)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_site_ok varchar(32)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_can_evacuate varchar(32)', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_actual_start timestamp', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_actual_end timestamp', v_table);
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS hot_work_leave_at timestamp', v_table);
        END IF;

        v_table := 'ent_permit_type_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NOT NULL THEN
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS valid_hours_max integer', v_table);
        END IF;

        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'work_unit_name', '作业单位', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'work_unit_leader', '作业单位负责人', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'site_safety_officer', '属地安全管理人员', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_location', '动火地点', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_method', '动火方式', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_matter', '动火具体事项', 'LONG_TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_plan_start', '动火计划开始时间', 'DATETIME', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_plan_end', '动火计划结束时间', 'DATETIME', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(
            rec.tenant_id, 'hot_work_operator_id', '动火操作人', 'ENTITY_REF',
            'dynamic-entity:external_worker', NULL);
        PERFORM dynamicbusiness.v467_field(
            rec.tenant_id, 'gas_tester_id', '气体检测人', 'ENTITY_REF',
            'dynamic-entity:external_worker', NULL);
        PERFORM dynamicbusiness.v467_field(
            rec.tenant_id, 'fire_assist_id', '现场喷水或灭火协助人', 'ENTITY_REF',
            'dynamic-entity:external_worker', NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_risks', '存在的风险', 'JSON', NULL, risk_options);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_other_harm', '其他伤害内容', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(
            rec.tenant_id, 'hot_work_site_ok', '现场条件是否可动火', 'ENUM', NULL, site_ok_options);
        PERFORM dynamicbusiness.v467_field(
            rec.tenant_id, 'hot_work_can_evacuate', '完工后是否可撤离', 'ENUM', NULL, evacuate_options);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_actual_start', '实际开始时间', 'DATETIME', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_actual_end', '实际完成时间', 'DATETIME', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'hot_work_leave_at', '离开现场时间', 'DATETIME', NULL, NULL);
        PERFORM dynamicbusiness.v467_field(rec.tenant_id, 'valid_hours_max', '有效期上限小时', 'NUMBER', NULL, NULL);

        FOR field_row IN
            SELECT * FROM (VALUES
                ('work_permit', 'work_unit_name', '作业单位', 'TEXT', false, 40),
                ('work_permit', 'work_unit_leader', '作业单位负责人', 'TEXT', false, 41),
                ('work_permit', 'site_safety_officer', '属地安全管理人员', 'TEXT', false, 42),
                ('work_permit', 'hot_work_location', '动火地点', 'TEXT', false, 43),
                ('work_permit', 'hot_work_method', '动火方式', 'TEXT', false, 44),
                ('work_permit', 'hot_work_matter', '动火具体事项', 'LONG_TEXT', false, 45),
                ('work_permit', 'hot_work_plan_start', '动火计划开始时间', 'DATETIME', false, 46),
                ('work_permit', 'hot_work_plan_end', '动火计划结束时间', 'DATETIME', false, 47),
                ('work_permit', 'hot_work_operator_id', '动火操作人', 'REF', false, 48),
                ('work_permit', 'gas_tester_id', '气体检测人', 'REF', false, 49),
                ('work_permit', 'fire_assist_id', '现场喷水或灭火协助人', 'REF', false, 50),
                ('work_permit', 'hot_work_risks', '存在的风险', 'JSON', false, 51),
                ('work_permit', 'hot_work_other_harm', '其他伤害内容', 'TEXT', false, 52),
                ('work_permit', 'hot_work_site_ok', '现场条件是否可动火', 'ENUM', false, 53),
                ('work_permit', 'hot_work_can_evacuate', '完工后是否可撤离', 'ENUM', false, 54),
                ('work_permit', 'hot_work_actual_start', '实际开始时间', 'DATETIME', false, 55),
                ('work_permit', 'hot_work_actual_end', '实际完成时间', 'DATETIME', false, 56),
                ('work_permit', 'hot_work_leave_at', '离开现场时间', 'DATETIME', false, 57),
                ('permit_type', 'valid_hours_max', '有效期上限小时', 'NUMBER', false, 10)
            ) AS t(entity_type_code, field_code, field_name, data_type, required, sort_order)
        LOOP
            SELECT id INTO v_field
            FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = field_row.field_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_field IS NULL THEN
                CONTINUE;
            END IF;
            INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                entity_type_code, field_code, field_name, data_type, required, description,
                sort_order, status, creator, updater, tenant_id, library_field_id,
                is_searchable, is_filterable, is_sortable, type_config
            )
            SELECT field_row.entity_type_code, field_row.field_code, field_row.field_name, field_row.data_type,
                   field_row.required, field_row.field_name, field_row.sort_order, 1, 'V467', 'V467',
                   rec.tenant_id, v_field, false, false, false,
                   CASE WHEN field_row.entity_type_code = 'work_permit'
                        THEN jsonb_build_object(
                            'createVisible', false, 'editVisible', false, 'detailVisible', false)
                        ELSE '{}'::jsonb END
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field own
                WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                  AND own.entity_type_code = field_row.entity_type_code
                  AND own.field_code = field_row.field_code
            );
        END LOOP;

        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible, target_entity_type
        )
        SELECT model.id, field.id, false, src.sort_order, 'V467', 'V467', false, rec.tenant_id,
               model.code, src.field_code, false, false, false, src.target_type
        FROM (VALUES
            ('work_unit_name', 40, NULL::text),
            ('work_unit_leader', 41, NULL),
            ('site_safety_officer', 42, NULL),
            ('hot_work_location', 43, NULL),
            ('hot_work_method', 44, NULL),
            ('hot_work_matter', 45, NULL),
            ('hot_work_plan_start', 46, NULL),
            ('hot_work_plan_end', 47, NULL),
            ('hot_work_operator_id', 48, 'external_worker'),
            ('gas_tester_id', 49, 'external_worker'),
            ('fire_assist_id', 50, 'external_worker'),
            ('hot_work_risks', 51, NULL),
            ('hot_work_other_harm', 52, NULL),
            ('hot_work_site_ok', 53, NULL),
            ('hot_work_can_evacuate', 54, NULL),
            ('hot_work_actual_start', 55, NULL),
            ('hot_work_actual_end', 56, NULL),
            ('hot_work_leave_at', 57, NULL)
        ) AS src(field_code, sort_order, target_type)
        JOIN dynamicbusiness.dynamic_model model
          ON model.tenant_id = rec.tenant_id AND model.code = 'MODEL-work-permit' AND model.deleted = false
        JOIN dynamicbusiness.dynamic_field field
          ON field.tenant_id = rec.tenant_id AND field.code = src.field_code AND field.deleted = false
        WHERE NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
            WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
              AND own.field_code = src.field_code AND own.deleted = false
        );

        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible
        )
        SELECT model.id, field.id, false, 10, 'V467', 'V467', false, rec.tenant_id,
               model.code, 'valid_hours_max', true, true, true
        FROM dynamicbusiness.dynamic_model model
        JOIN dynamicbusiness.dynamic_field field
          ON field.tenant_id = rec.tenant_id AND field.code = 'valid_hours_max' AND field.deleted = false
        WHERE model.tenant_id = rec.tenant_id AND model.code = 'MODEL-permit-type' AND model.deleted = false
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
              WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                AND own.field_code = 'valid_hours_max' AND own.deleted = false
          );

        SELECT id INTO v_model
        FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-permit-type' AND deleted = false
        ORDER BY id LIMIT 1;
        SELECT id INTO v_category
        FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'permit_type_root' AND deleted = false
        ORDER BY id LIMIT 1;

        IF to_regclass('dynamicbusiness.ent_permit_type_t' || rec.tenant_id::text) IS NOT NULL AND v_model IS NOT NULL THEN
            EXECUTE format(
                'UPDATE dynamicbusiness.%I SET name = $1, type_note = $2, valid_hours_max = $3, sort = $4,'
                || ' updater = $5, update_time = CURRENT_TIMESTAMP'
                || ' WHERE tenant_id = $6 AND code = $7 AND deleted = false',
                'ent_permit_type_t' || rec.tenant_id::text)
            USING '动火二级', '有效期上限 72 小时', 72, 2, 'V467', rec.tenant_id, 'permit-type-hot-work';

            FOR seed IN
                SELECT * FROM (VALUES
                    ('permit-type-hot-work-special', '动火特级', '有效期上限 8 小时', 8, 0),
                    ('permit-type-hot-work-l1', '动火一级', '有效期上限 8 小时', 8, 1)
                ) AS t(code, name, note, hours, sort_no)
            LOOP
                EXECUTE format(
                    'SELECT id FROM dynamicbusiness.%I WHERE tenant_id = $1 AND code = $2 AND deleted = false LIMIT 1',
                    'ent_permit_type_t' || rec.tenant_id::text)
                INTO v_entity
                USING rec.tenant_id, seed.code;
                IF v_entity IS NULL THEN
                    EXECUTE format($c$
                        INSERT INTO dynamicbusiness.%I (
                            tenant_id, entity_type_code, model_id, name, code, sort, status,
                            required_certificate_range, type_note, valid_hours_max,
                            creator, updater, deleted)
                        VALUES ($1, 'permit_type', $2, $3, $4, $5, 1, '动火', $6, $7, 'V467', 'V467', false)
                        RETURNING id
                    $c$, 'ent_permit_type_t' || rec.tenant_id::text)
                    INTO v_entity
                    USING rec.tenant_id, v_model, seed.name, seed.code, seed.sort_no, seed.note, seed.hours;
                ELSE
                    EXECUTE format(
                        'UPDATE dynamicbusiness.%I SET name = $1, type_note = $2, valid_hours_max = $3,'
                        || ' required_certificate_range = $4, updater = $5, update_time = CURRENT_TIMESTAMP'
                        || ' WHERE id = $6',
                        'ent_permit_type_t' || rec.tenant_id::text)
                    USING seed.name, seed.note, seed.hours, '动火', 'V467', v_entity;
                END IF;
                IF v_category IS NOT NULL AND v_entity IS NOT NULL THEN
                    EXECUTE format($c$
                        INSERT INTO dynamicbusiness.%I (
                            entity_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id)
                        SELECT $1, $2, 'permit_type', $3, 'V467', 'V467', false, $4
                        WHERE NOT EXISTS (
                            SELECT 1 FROM dynamicbusiness.%I own
                            WHERE own.deleted = false AND own.entity_id = $1 AND own.category_id = $2
                        )
                    $c$, 'dynamic_entity_category_relation_t' || rec.tenant_id::text,
                         'dynamic_entity_category_relation_t' || rec.tenant_id::text)
                    USING v_entity, v_category, seed.sort_no, rec.tenant_id;
                END IF;
            END LOOP;
        END IF;
    END LOOP;
END $$;

UPDATE dynamicbusiness.dynamic_operation
SET criteria = criteria || '[{"rule":"hot_work_face_ready"}]'::jsonb,
    updater = 'V467', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND entity_type_code = 'work_permit' AND operation_code = 'submit'
  AND criteria::text NOT LIKE '%hot_work_face_ready%';

UPDATE dynamicbusiness.dynamic_operation
SET criteria = criteria || '[{"rule":"hot_work_site_cleared"}]'::jsonb,
    updater = 'V467', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND entity_type_code = 'work_permit' AND operation_code = 'start'
  AND criteria::text NOT LIKE '%hot_work_site_cleared%';

UPDATE dynamicbusiness.dynamic_operation
SET criteria = criteria || '[{"rule":"hot_work_evacuate_ok"}]'::jsonb,
    updater = 'V467', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND entity_type_code = 'work_permit' AND operation_code = 'close'
  AND criteria::text NOT LIKE '%hot_work_evacuate_ok%';

DROP FUNCTION dynamicbusiness.v467_field(bigint, text, text, text, text, text);
