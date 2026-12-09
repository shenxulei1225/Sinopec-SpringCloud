-- 作业票目录。十种票是这一本目录的十个型号。
-- 每种票都有的栏是基础字段。某种票票头上才有的栏是该型号的扩展字段。
-- 只给已经有作业许可的租户建。目录已经在时不插第二份。
-- 不管什么：不把动火地点写进作业内容，不按表名再猜分组。

SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v496_field(
    p_tenant bigint, p_code text, p_name text, p_type text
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
        RETURN v_id;
    END IF;
    SELECT id INTO v_src
    FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND deleted = false
    ORDER BY id LIMIT 1;
    IF v_src IS NULL THEN
        RETURN NULL;
    END IF;
    CREATE TEMP TABLE v496_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v496_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code, name = p_name, type = p_type, description = p_name,
        options = NULL, provider_code = NULL,
        creator = 'V496', updater = 'V496',
        create_time = CURRENT_TIMESTAMP, update_time = CURRENT_TIMESTAMP,
        deleted = false, tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v496_field;
    SELECT id INTO v_id FROM v496_field;
    DROP TABLE v496_field;
    RETURN v_id;
END;
$$;

DO $$
DECLARE
    rec record;
    spec record;
    model_row record;
    v_field bigint;
    v_table text;
    v_group text;
    v_src_data bigint;
    v_src_model bigint;
    v_data bigint;
    v_model_layout bigint;
    v_row record;
    v_props bigint;
    v_rel record;
    v_cat bigint;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'work_permit'
    LOOP
        SELECT group_name INTO v_group
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'work_permit' AND deleted = false
        ORDER BY id LIMIT 1;

        v_table := 'ent_work_ticket_t' || rec.tenant_id::text;
        EXECUTE format('CREATE SEQUENCE IF NOT EXISTS dynamicbusiness.%I', v_table || '_id_seq');
        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigint PRIMARY KEY DEFAULT nextval(%L),
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'work_ticket',
                model_id bigint NOT NULL,
                domain varchar(128),
                name varchar(255) NOT NULL,
                code varchar(255),
                parent_id bigint DEFAULT 0,
                tree_path varchar(1024),
                sort integer DEFAULT 0,
                status integer DEFAULT 1,
                custom_fields jsonb DEFAULT '{}'::jsonb,
                creator varchar(64),
                create_time timestamp DEFAULT CURRENT_TIMESTAMP,
                updater varchar(64),
                update_time timestamp DEFAULT CURRENT_TIMESTAMP,
                deleted boolean DEFAULT false,
                source_work_id bigint,
                related_ticket_no varchar(500),
                risk_result text,
                work_start timestamp,
                work_end timestamp,
                safety_measures text,
                briefing_by varchar(200),
                briefing_to varchar(200),
                leader_opinion text,
                unit_opinion text,
                completion_check text
            )$c$, v_table, 'dynamicbusiness.' || v_table || '_id_seq', rec.tenant_id::text);

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'work_ticket' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'work_ticket', '作业票', '按作业内容开出的安全作业票', '作业票',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V496', 'V496', false, rec.tenant_id, v_group, 'NATIVE', 'MULTI';
        END IF;

        FOR model_row IN
            SELECT * FROM (VALUES
                ('MODEL-work-ticket-hot', '动火安全作业票', 1, '票面表单:35'),
                ('MODEL-work-ticket-confined', '受限空间安全作业票', 2, '票面表单:36'),
                ('MODEL-work-ticket-blind', '盲板抽堵安全作业票', 3, '票面表单:37'),
                ('MODEL-work-ticket-height', '高处安全作业票', 4, '票面表单:38'),
                ('MODEL-work-ticket-lift', '吊装安全作业票', 5, '票面表单:39'),
                ('MODEL-work-ticket-electric', '临时用电安全作业票', 6, '票面表单:40'),
                ('MODEL-work-ticket-excavate', '动土安全作业票', 7, '票面表单:41'),
                ('MODEL-work-ticket-road', '断路安全作业票', 8, '票面表单:42'),
                ('MODEL-work-ticket-pipe', '管线打开作业票', 9, '票面表单:43'),
                ('MODEL-work-ticket-radio', '射线探伤作业票', 10, '票面表单:44')
            ) AS t(code, name, sort, description)
        LOOP
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model
                WHERE tenant_id = rec.tenant_id AND code = model_row.code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_model (
                    code, name, entity_type_code, description, status, sort,
                    creator, updater, deleted, tenant_id, governance_status
                ) VALUES (
                    model_row.code, model_row.name, 'work_ticket', model_row.description, 1, model_row.sort,
                    'V496', 'V496', false, rec.tenant_id, 'COMPANY'
                );
            END IF;
        END LOOP;

        FOR spec IN
            SELECT * FROM (VALUES
                ('source_work_id', '来源作业', 'ENTITY_REF', 'REF', true, 1),
                ('related_ticket_no', '关联的其他特殊作业及安全作业票编号', 'TEXT', 'TEXT', false, 2),
                ('risk_result', '风险辨识结果', 'LONG_TEXT', 'LONG_TEXT', false, 3),
                ('work_start', '作业实施开始时间', 'DATETIME', 'DATETIME', false, 4),
                ('work_end', '作业实施结束时间', 'DATETIME', 'DATETIME', false, 5),
                ('safety_measures', '安全措施', 'LONG_TEXT', 'LONG_TEXT', false, 6),
                ('briefing_by', '安全交底人', 'TEXT', 'TEXT', false, 7),
                ('briefing_to', '接受交底人', 'TEXT', 'TEXT', false, 8),
                ('leader_opinion', '作业负责人意见', 'LONG_TEXT', 'LONG_TEXT', false, 9),
                ('unit_opinion', '所在单位意见', 'LONG_TEXT', 'LONG_TEXT', false, 10),
                ('completion_check', '完工验收', 'LONG_TEXT', 'LONG_TEXT', false, 11)
            ) AS t(field_code, field_name, library_type, data_type, required, sort_order)
        LOOP
            v_field := dynamicbusiness.v496_field(rec.tenant_id, spec.field_code, spec.field_name, spec.library_type);
            IF v_field IS NULL THEN
                CONTINUE;
            END IF;
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'work_ticket'
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'work_ticket', spec.field_code, spec.field_name, spec.data_type, spec.required,
                    spec.field_name, spec.sort_order, 1, 'V496', 'V496', rec.tenant_id, v_field,
                    false, false, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible, field_source,
                target_entity_type
            )
            SELECT model.id, v_field, spec.required, spec.sort_order, 'V496', 'V496', false, rec.tenant_id,
                   model.code, spec.field_code, true, true, true, 'BASE',
                   CASE WHEN spec.field_code = 'source_work_id' THEN 'standard_work' ELSE NULL END
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id AND model.entity_type_code = 'work_ticket' AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;

        FOR spec IN
            SELECT * FROM (VALUES
                ('MODEL-work-ticket-hot', 'apply_unit', '作业申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-hot', 'apply_time', '作业申请时间', 'DATETIME', 21),
                ('MODEL-work-ticket-hot', 'ticket_work_content', '作业内容', 'LONG_TEXT', 22),
                ('MODEL-work-ticket-hot', 'hot_place', '动火地点及部位', 'TEXT', 23),
                ('MODEL-work-ticket-hot', 'hot_level', '动火作业级别', 'TEXT', 24),
                ('MODEL-work-ticket-hot', 'hot_method', '动火方式', 'TEXT', 25),
                ('MODEL-work-ticket-hot', 'hot_person', '动火人', 'TEXT', 26),
                ('MODEL-work-ticket-hot', 'cert_no', '证书编号', 'TEXT', 27),
                ('MODEL-work-ticket-hot', 'work_unit', '作业单位', 'TEXT', 28),
                ('MODEL-work-ticket-hot', 'work_leader', '作业负责人', 'TEXT', 29),
                ('MODEL-work-ticket-confined', 'apply_unit', '作业申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-confined', 'apply_time', '作业申请时间', 'DATETIME', 21),
                ('MODEL-work-ticket-confined', 'space_name', '受限空间名称', 'TEXT', 22),
                ('MODEL-work-ticket-confined', 'original_medium', '原有介质', 'TEXT', 23),
                ('MODEL-work-ticket-confined', 'ticket_work_content', '作业内容', 'LONG_TEXT', 24),
                ('MODEL-work-ticket-confined', 'work_unit', '作业单位', 'TEXT', 25),
                ('MODEL-work-ticket-confined', 'work_leader', '作业负责人', 'TEXT', 26),
                ('MODEL-work-ticket-confined', 'workers', '作业人', 'TEXT', 27),
                ('MODEL-work-ticket-confined', 'guardian', '监护人', 'TEXT', 28),
                ('MODEL-work-ticket-blind', 'apply_unit', '申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-blind', 'work_unit', '作业单位', 'TEXT', 21),
                ('MODEL-work-ticket-blind', 'blind_kind', '作业类别', 'TEXT', 22),
                ('MODEL-work-ticket-blind', 'pipe_name', '设备管道名称', 'TEXT', 23),
                ('MODEL-work-ticket-blind', 'medium_name', '介质', 'TEXT', 24),
                ('MODEL-work-ticket-blind', 'medium_temp', '温度', 'TEXT', 25),
                ('MODEL-work-ticket-blind', 'medium_pressure', '压力', 'TEXT', 26),
                ('MODEL-work-ticket-blind', 'blind_no', '盲板编号', 'TEXT', 27),
                ('MODEL-work-ticket-blind', 'blind_material', '盲板材质', 'TEXT', 28),
                ('MODEL-work-ticket-blind', 'blind_spec', '盲板规格', 'TEXT', 29),
                ('MODEL-work-ticket-blind', 'workers', '作业人', 'TEXT', 30),
                ('MODEL-work-ticket-blind', 'guardian', '监护人', 'TEXT', 31),
                ('MODEL-work-ticket-height', 'apply_unit', '申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-height', 'apply_time', '申请时间', 'DATETIME', 21),
                ('MODEL-work-ticket-height', 'work_place', '作业地点', 'TEXT', 22),
                ('MODEL-work-ticket-height', 'work_height', '作业高度', 'TEXT', 23),
                ('MODEL-work-ticket-height', 'work_level', '作业级别', 'TEXT', 24),
                ('MODEL-work-ticket-height', 'work_unit', '作业单位', 'TEXT', 25),
                ('MODEL-work-ticket-height', 'ticket_work_content', '作业内容', 'LONG_TEXT', 26),
                ('MODEL-work-ticket-height', 'workers', '作业人', 'TEXT', 27),
                ('MODEL-work-ticket-height', 'work_leader', '作业负责人', 'TEXT', 28),
                ('MODEL-work-ticket-height', 'guardian', '监护人', 'TEXT', 29),
                ('MODEL-work-ticket-lift', 'lift_place', '吊装地点', 'TEXT', 20),
                ('MODEL-work-ticket-lift', 'lift_tool', '吊装工具名称', 'TEXT', 21),
                ('MODEL-work-ticket-lift', 'lift_content', '吊物内容', 'TEXT', 22),
                ('MODEL-work-ticket-lift', 'lift_weight', '吊物质量', 'TEXT', 23),
                ('MODEL-work-ticket-lift', 'lift_level', '吊装作业级别', 'TEXT', 24),
                ('MODEL-work-ticket-lift', 'work_unit', '作业单位', 'TEXT', 25),
                ('MODEL-work-ticket-lift', 'lift_person', '吊装作业人', 'TEXT', 26),
                ('MODEL-work-ticket-lift', 'rigger', '司索人', 'TEXT', 27),
                ('MODEL-work-ticket-lift', 'commander', '指挥人员', 'TEXT', 28),
                ('MODEL-work-ticket-lift', 'guardian', '监护人', 'TEXT', 29),
                ('MODEL-work-ticket-electric', 'apply_unit', '申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-electric', 'apply_time', '申请时间', 'DATETIME', 21),
                ('MODEL-work-ticket-electric', 'work_place', '作业地点', 'TEXT', 22),
                ('MODEL-work-ticket-electric', 'ticket_work_content', '作业内容', 'LONG_TEXT', 23),
                ('MODEL-work-ticket-electric', 'power_point', '电源接入点', 'TEXT', 24),
                ('MODEL-work-ticket-electric', 'power_permit', '许可用电功率', 'TEXT', 25),
                ('MODEL-work-ticket-electric', 'voltage', '工作电压', 'TEXT', 26),
                ('MODEL-work-ticket-electric', 'power_device', '用电设备及额定功率', 'TEXT', 27),
                ('MODEL-work-ticket-electric', 'power_user', '用电人', 'TEXT', 28),
                ('MODEL-work-ticket-electric', 'work_leader', '作业负责人', 'TEXT', 29),
                ('MODEL-work-ticket-electric', 'guardian', '监护人', 'TEXT', 30),
                ('MODEL-work-ticket-excavate', 'apply_unit', '申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-excavate', 'work_place', '作业地点', 'TEXT', 21),
                ('MODEL-work-ticket-excavate', 'ticket_work_content', '作业内容', 'LONG_TEXT', 22),
                ('MODEL-work-ticket-excavate', 'dig_scope', '作业范围、内容、方式', 'TEXT', 23),
                ('MODEL-work-ticket-excavate', 'work_unit', '作业单位', 'TEXT', 24),
                ('MODEL-work-ticket-excavate', 'work_leader', '作业负责人', 'TEXT', 25),
                ('MODEL-work-ticket-excavate', 'workers', '作业人', 'TEXT', 26),
                ('MODEL-work-ticket-excavate', 'guardian', '监护人', 'TEXT', 27),
                ('MODEL-work-ticket-road', 'apply_unit', '申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-road', 'work_unit', '作业单位', 'TEXT', 21),
                ('MODEL-work-ticket-road', 'related_unit', '涉及相关单位', 'TEXT', 22),
                ('MODEL-work-ticket-road', 'road_reason', '断路原因', 'TEXT', 23),
                ('MODEL-work-ticket-road', 'road_section', '断路地段及相关说明', 'LONG_TEXT', 24),
                ('MODEL-work-ticket-road', 'workers', '作业人', 'TEXT', 25),
                ('MODEL-work-ticket-road', 'work_leader', '作业负责人', 'TEXT', 26),
                ('MODEL-work-ticket-road', 'guardian', '监护人', 'TEXT', 27),
                ('MODEL-work-ticket-pipe', 'apply_unit', '申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-pipe', 'work_place', '作业地点', 'TEXT', 21),
                ('MODEL-work-ticket-pipe', 'pipe_name', '管线名称', 'TEXT', 22),
                ('MODEL-work-ticket-pipe', 'medium_name', '介质', 'TEXT', 23),
                ('MODEL-work-ticket-pipe', 'medium_temp', '温度', 'TEXT', 24),
                ('MODEL-work-ticket-pipe', 'medium_pressure', '压力', 'TEXT', 25),
                ('MODEL-work-ticket-pipe', 'open_method', '打开方式', 'TEXT', 26),
                ('MODEL-work-ticket-pipe', 'isolation_point', '隔离点', 'TEXT', 27),
                ('MODEL-work-ticket-pipe', 'workers', '作业人', 'TEXT', 28),
                ('MODEL-work-ticket-pipe', 'guardian', '监护人', 'TEXT', 29),
                ('MODEL-work-ticket-radio', 'apply_unit', '申请单位', 'TEXT', 20),
                ('MODEL-work-ticket-radio', 'work_place', '作业地点', 'TEXT', 21),
                ('MODEL-work-ticket-radio', 'radio_method', '探伤方式', 'TEXT', 22),
                ('MODEL-work-ticket-radio', 'source_kind', '源种类', 'TEXT', 23),
                ('MODEL-work-ticket-radio', 'source_activity', '活度', 'TEXT', 24),
                ('MODEL-work-ticket-radio', 'warning_range', '警戒范围', 'TEXT', 25),
                ('MODEL-work-ticket-radio', 'workers', '作业人', 'TEXT', 26),
                ('MODEL-work-ticket-radio', 'cert_no', '证书编号', 'TEXT', 27),
                ('MODEL-work-ticket-radio', 'guardian', '监护人', 'TEXT', 28)
            ) AS t(model_code, field_code, field_name, data_type, sort_order)
        LOOP
            v_field := dynamicbusiness.v496_field(rec.tenant_id, spec.field_code, spec.field_name, spec.data_type);
            IF v_field IS NULL THEN
                CONTINUE;
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible, field_source
            )
            SELECT model.id, v_field, false, spec.sort_order, 'V496', 'V496', false, rec.tenant_id,
                   spec.model_code, spec.field_code, true, true, true, 'CUSTOM'
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id AND model.code = spec.model_code AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;

        UPDATE dynamicbusiness.dynamic_field
        SET provider_code = 'dynamic-entity:standard_work', updater = 'V496', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND code = 'source_work_id' AND deleted = false;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category_type
            WHERE tenant_id = rec.tenant_id AND category_type_code = 'work_ticket' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category_type (
                category_type_code, name, description, status, tenant_id, creator, updater, deleted,
                category_mode, entity_association_mode
            ) VALUES (
                'work_ticket', '作业票', '数据类型「作业票」默认分类',
                1, rec.tenant_id, 'V496', 'V496', false, 'SIMPLE', 'MULTI'
            );
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'work_ticket_root' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                NULL, '作业票', 'work_ticket_root', 'work_ticket', 1, 1, 1, '作业票',
                'V496', 'V496', false, rec.tenant_id, NULL
            );
        END IF;

        FOR model_row IN
            SELECT * FROM (VALUES
                ('MODEL-work-ticket-hot', 'wt-cat-hot', '动火安全作业票', 1),
                ('MODEL-work-ticket-confined', 'wt-cat-confined', '受限空间安全作业票', 2),
                ('MODEL-work-ticket-blind', 'wt-cat-blind', '盲板抽堵安全作业票', 3),
                ('MODEL-work-ticket-height', 'wt-cat-height', '高处安全作业票', 4),
                ('MODEL-work-ticket-lift', 'wt-cat-lift', '吊装安全作业票', 5),
                ('MODEL-work-ticket-electric', 'wt-cat-electric', '临时用电安全作业票', 6),
                ('MODEL-work-ticket-excavate', 'wt-cat-excavate', '动土安全作业票', 7),
                ('MODEL-work-ticket-road', 'wt-cat-road', '断路安全作业票', 8),
                ('MODEL-work-ticket-pipe', 'wt-cat-pipe', '管线打开作业票', 9),
                ('MODEL-work-ticket-radio', 'wt-cat-radio', '射线探伤作业票', 10)
            ) AS t(model_code, category_code, category_name, sort)
        LOOP
            SELECT id INTO v_cat
            FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'work_ticket_root' AND deleted = false
            ORDER BY id LIMIT 1;
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_category
                WHERE tenant_id = rec.tenant_id AND code = model_row.category_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_category (
                    parent_id, name, code, category_type_code, level, sort, status, description,
                    creator, updater, deleted, tenant_id, parent_code
                ) VALUES (
                    v_cat, model_row.category_name, model_row.category_code, 'work_ticket', 2, model_row.sort, 1,
                    model_row.category_name, 'V496', 'V496', false, rec.tenant_id, 'work_ticket_root'
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_category_relation (
                model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                model_code, category_code)
            SELECT model.id, category.id, 'work_ticket', model_row.sort, 'V496', 'V496', false, rec.tenant_id,
                   model_row.model_code, model_row.category_code
            FROM dynamicbusiness.dynamic_model model
            JOIN dynamicbusiness.dynamic_category category
              ON category.tenant_id = rec.tenant_id AND category.code = model_row.category_code AND category.deleted = false
            WHERE model.tenant_id = rec.tenant_id AND model.code = model_row.model_code AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
                  WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                    AND own.model_code = model_row.model_code AND own.category_code = model_row.category_code
              );
            IF to_regclass('dynamicbusiness.dynamic_model_category_relation_t' || rec.tenant_id::text) IS NOT NULL THEN
                EXECUTE format($c$
                    INSERT INTO dynamicbusiness.%I (
                        model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                        model_code, category_code)
                    SELECT model.id, category.id, 'work_ticket', %s, 'V496', 'V496', false, %s,
                           %L, %L
                    FROM dynamicbusiness.dynamic_model model
                    JOIN dynamicbusiness.dynamic_category category
                      ON category.tenant_id = %s AND category.code = %L AND category.deleted = false
                    WHERE model.tenant_id = %s AND model.code = %L AND model.deleted = false
                      AND NOT EXISTS (
                          SELECT 1 FROM dynamicbusiness.%I own
                          WHERE own.tenant_id = %s AND own.deleted = false
                            AND own.model_code = %L AND own.category_code = %L
                      )
                $c$, 'dynamic_model_category_relation_t' || rec.tenant_id::text,
                     model_row.sort, rec.tenant_id::text, model_row.model_code, model_row.category_code,
                     rec.tenant_id::text, model_row.category_code,
                     rec.tenant_id::text, model_row.model_code,
                     'dynamic_model_category_relation_t' || rec.tenant_id::text,
                     rec.tenant_id::text, model_row.model_code, model_row.category_code);
            END IF;
        END LOOP;

        SELECT data_layout_id, model_layout_id INTO v_src_data, v_src_model
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'work_permit' AND deleted = false
        ORDER BY id LIMIT 1;

        IF v_src_data IS NOT NULL AND v_src_model IS NOT NULL AND EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'work_ticket' AND deleted = false
              AND data_layout_id IS NULL
        ) THEN
            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '数据页签·work_ticket', false, source_template_id, 'V496', 'V496', false, rec.tenant_id, settings_json
            FROM dynamicbusiness.dm_workbench_layout WHERE id = v_src_data
            RETURNING id INTO v_data;

            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '模型管理·work_ticket', false, source_template_id, 'V496', 'V496', false, rec.tenant_id, settings_json
            FROM dynamicbusiness.dm_workbench_layout WHERE id = v_src_model
            RETURNING id INTO v_model_layout;

            FOR v_row IN
                SELECT * FROM dynamicbusiness.dm_data_tab_layout
                WHERE layout_id IN (v_src_data, v_src_model) AND deleted = false
                ORDER BY id
            LOOP
                v_props := NULL;
                IF v_row.props_id IS NOT NULL THEN
                    INSERT INTO platformresource.pr_component_props (
                        is_template, component_id, component_code, data_source, template_id,
                        schema_version, props, props_override, name, status, sort, description,
                        creator, updater, deleted, tenant_id)
                    SELECT is_template, component_id, component_code, data_source, template_id,
                           schema_version,
                           replace(replace(props::text, 'work_permit', 'work_ticket'), '作业许可', '作业票'),
                           props_override, name, status, sort, description,
                           'V496', 'V496', false, rec.tenant_id
                    FROM platformresource.pr_component_props
                    WHERE id = v_row.props_id
                    RETURNING id INTO v_props;
                END IF;
                INSERT INTO dynamicbusiness.dm_data_tab_layout (
                    tenant_id, entity_type_code, column_kind, tab_id, props_id, enabled,
                    column_meta, creator, updater, deleted, layout_id)
                VALUES (
                    rec.tenant_id, 'work_ticket', v_row.column_kind, v_row.tab_id, v_props, v_row.enabled,
                    replace(replace(COALESCE(v_row.column_meta::text, '{}'), 'work_permit', 'work_ticket'), '作业许可', '作业票')::jsonb,
                    'V496', 'V496', false,
                    CASE WHEN v_row.layout_id = v_src_data THEN v_data ELSE v_model_layout END);
            END LOOP;

            UPDATE dynamicbusiness.dynamic_entity_type
            SET data_layout_id = v_data, model_layout_id = v_model_layout,
                updater = 'V496', update_time = CURRENT_TIMESTAMP
            WHERE tenant_id = rec.tenant_id AND code = 'work_ticket' AND deleted = false;
        END IF;
    END LOOP;
END;
$$;

DROP FUNCTION dynamicbusiness.v496_field(bigint, text, text, text);

UPDATE tenant_capability_pack
SET opened_page_codes = opened_page_codes || ',work-ticket',
    updater = 'V496',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND pack_code = 'work-management'
  AND opened_page_codes IS NOT NULL
  AND opened_page_codes <> ''
  AND position('work-ticket' IN opened_page_codes) = 0;

INSERT INTO tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT parent.tenant_id, parent.id, '作业票', 'work-ticket', 8, 'V496', 'V496', false
FROM tenant_portal_menu parent
WHERE parent.deleted = false
  AND parent.parent_id IS NULL
  AND (parent.page_code IS NULL OR parent.page_code = '')
  AND parent.title = '作业管理'
  AND NOT EXISTS (
      SELECT 1 FROM tenant_portal_menu own
      WHERE own.tenant_id = parent.tenant_id AND own.deleted = false
        AND own.page_code = 'work-ticket'
  );

INSERT INTO dynamic_page_role_grant (
    role_id, page_code, action, creator, updater, tenant_id
)
SELECT DISTINCT g.role_id, 'work-ticket', g.action, 'V496', 'V496', g.tenant_id
FROM dynamic_page_role_grant g
WHERE g.deleted = false
  AND g.page_code = 'work-permit'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_page_role_grant own
      WHERE own.deleted = false
        AND own.role_id = g.role_id
        AND own.tenant_id = g.tenant_id
        AND own.page_code = 'work-ticket'
        AND own.action = g.action
  );
