-- 企业登记在外部施工单位。单位证补上证面栏，并挂到已登记的企业。
-- 管什么：单位补统一社会信用代码、法定代表人、住所、经济类型。单位证补发证日期、有效期起、证书扫描件，以及该证自己的业务范围或许可范围。人员证按证面补初领日期、批准日期、作业类别、操作项目、应复审日期、档案编码、项目代号。
-- 不管什么：不新建第二本企业目录。人员证不写所属企业，人仍挂在外部施工人员。不在许可核对里读取单位证。
-- 禁止：打开页面时补企业或补证。

SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v457_field(
    p_tenant bigint, p_code text, p_name text, p_type text, p_options text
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
            options = COALESCE(p_options, options),
            updater = 'V457', update_time = CURRENT_TIMESTAMP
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
    CREATE TEMP TABLE v457_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v457_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code, name = p_name, type = p_type, description = p_name,
        options = p_options, creator = 'V457', updater = 'V457',
        create_time = CURRENT_TIMESTAMP, update_time = CURRENT_TIMESTAMP,
        deleted = false, tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v457_field;
    SELECT id INTO v_id FROM v457_field;
    DROP TABLE v457_field;
    RETURN v_id;
END;
$$;

DO $$
DECLARE
    rec record;
    field_row record;
    v_field bigint;
    v_table text;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code IN ('external_contractor', 'unit_qualification', 'person_certificate')
    LOOP
        FOREACH v_table IN ARRAY ARRAY[
            'ent_external_contractor_t' || rec.tenant_id::text,
            'ent_unit_qualification_t' || rec.tenant_id::text,
            'ent_person_certificate_t' || rec.tenant_id::text
        ]
        LOOP
            IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
                CONTINUE;
            END IF;
            IF v_table LIKE 'ent_external_contractor%' THEN
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS credit_code varchar(32)', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS legal_representative varchar(64)', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS registered_address varchar(255)', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS economic_type varchar(64)', v_table);
            ELSIF v_table LIKE 'ent_unit_qualification%' THEN
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_issued_on date', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_valid_from date', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_attachment text', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS uq_business_scope varchar(255)', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS uq_license_scope varchar(64)', v_table);
            ELSE
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_issued_on date', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_valid_from date', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_initial_date date', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_approved_on date', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_review_due date', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_job_category varchar(64)', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_operation_item varchar(64)', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_archive_no varchar(32)', v_table);
                EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS certificate_item_code varchar(32)', v_table);
            END IF;
        END LOOP;

        FOR field_row IN
            SELECT * FROM (VALUES
                ('credit_code', '统一社会信用代码', 'TEXT', NULL),
                ('legal_representative', '法定代表人', 'TEXT', NULL),
                ('registered_address', '住所', 'TEXT', NULL),
                ('economic_type', '经济类型', 'TEXT', NULL),
                ('certificate_issued_on', '发证日期', 'DATE', NULL),
                ('certificate_valid_from', '有效期起', 'DATE', NULL),
                ('certificate_initial_date', '初领日期', 'DATE', NULL),
                ('certificate_approved_on', '批准日期', 'DATE', NULL),
                ('certificate_review_due', '应复审日期', 'DATE', NULL),
                ('certificate_archive_no', '档案编码', 'TEXT', NULL),
                ('uq_business_scope', '业务范围', 'TEXT', NULL),
                ('uq_license_scope', '许可范围', 'TEXT', NULL),
                ('certificate_job_category', '作业类别', 'ENUM',
                    '[{"label":"电工作业","value":"电工作业"},{"label":"焊接与热切割作业","value":"焊接与热切割作业"},{"label":"高处作业","value":"高处作业"}]'),
                ('certificate_operation_item', '操作项目', 'ENUM',
                    '[{"label":"低压电工作业","value":"低压电工作业"},{"label":"高压电工作业","value":"高压电工作业"},{"label":"电力电缆作业","value":"电力电缆作业"},{"label":"防爆电气作业","value":"防爆电气作业"},{"label":"熔化焊接与热切割作业","value":"熔化焊接与热切割作业"},{"label":"压力焊作业","value":"压力焊作业"},{"label":"钎焊作业","value":"钎焊作业"},{"label":"登高架设作业","value":"登高架设作业"},{"label":"高处安装、维护、拆除作业","value":"高处安装、维护、拆除作业"}]'),
                ('certificate_item_code', '项目代号', 'ENUM',
                    '[{"label":"起重机指挥（Q1）","value":"起重机指挥（Q1）"}]')
            ) AS t(code, name, data_type, options)
        LOOP
            PERFORM dynamicbusiness.v457_field(rec.tenant_id, field_row.code, field_row.name, field_row.data_type, field_row.options);
        END LOOP;

        FOR field_row IN
            SELECT * FROM (VALUES
                ('external_contractor', 'credit_code', '统一社会信用代码', 'TEXT', true, 5),
                ('external_contractor', 'legal_representative', '法定代表人', 'TEXT', true, 6),
                ('external_contractor', 'registered_address', '住所', 'TEXT', true, 7),
                ('external_contractor', 'economic_type', '经济类型', 'TEXT', true, 8),
                ('unit_qualification', 'certificate_issued_on', '发证日期', 'DATE', true, 5),
                ('unit_qualification', 'certificate_valid_from', '有效期起', 'DATE', true, 6),
                ('unit_qualification', 'certificate_attachment', '证书扫描件', 'TEXT', false, 7),
                ('unit_qualification', 'uq_business_scope', '业务范围', 'TEXT', false, 20),
                ('unit_qualification', 'uq_license_scope', '许可范围', 'TEXT', false, 21),
                ('person_certificate', 'certificate_valid_from', '有效期起', 'DATE', true, 5),
                ('person_certificate', 'certificate_issued_on', '发证日期', 'DATE', false, 6),
                ('person_certificate', 'certificate_initial_date', '初领日期', 'DATE', false, 7),
                ('person_certificate', 'certificate_approved_on', '批准日期', 'DATE', false, 8),
                ('person_certificate', 'certificate_review_due', '应复审日期', 'DATE', false, 9),
                ('person_certificate', 'certificate_job_category', '作业类别', 'ENUM', false, 10),
                ('person_certificate', 'certificate_operation_item', '操作项目', 'ENUM', false, 11),
                ('person_certificate', 'certificate_archive_no', '档案编码', 'TEXT', false, 12),
                ('person_certificate', 'certificate_item_code', '项目代号', 'ENUM', false, 13)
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
                is_searchable, is_filterable, is_sortable
            )
            SELECT field_row.entity_type_code, field_row.field_code, field_row.field_name, field_row.data_type, field_row.required,
                   field_row.field_name, field_row.sort_order, 1, 'V457', 'V457', rec.tenant_id, v_field,
                   false, false, false
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field own
                WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                  AND own.entity_type_code = field_row.entity_type_code
                  AND own.field_code = field_row.field_code
            );
        END LOOP;

        UPDATE dynamicbusiness.dynamic_entity_type_base_field
        SET type_config = COALESCE(type_config, '{}'::jsonb) || jsonb_build_object(
                'createVisible', false, 'editVisible', false, 'detailVisible', false),
            updater = 'V457', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND deleted = false
          AND (
              (entity_type_code = 'unit_qualification' AND field_code IN ('uq_business_scope', 'uq_license_scope'))
              OR (entity_type_code = 'person_certificate' AND field_code IN (
                  'certificate_issued_on', 'certificate_initial_date', 'certificate_approved_on',
                  'certificate_review_due', 'certificate_job_category', 'certificate_operation_item',
                  'certificate_archive_no', 'certificate_item_code'))
          );

        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible, default_value
        )
        SELECT model.id, field.id, src.required, src.sort_order, 'V457', 'V457', false, rec.tenant_id,
               model.code, src.field_code, true, true, true, src.default_value
        FROM (VALUES
            ('MODEL-external-contractor', 'credit_code', true, 5, NULL::text),
            ('MODEL-external-contractor', 'legal_representative', true, 6, NULL),
            ('MODEL-external-contractor', 'registered_address', true, 7, NULL),
            ('MODEL-external-contractor', 'economic_type', true, 8, NULL)
        ) AS src(model_code, field_code, required, sort_order, default_value)
        JOIN dynamicbusiness.dynamic_model model
          ON model.tenant_id = rec.tenant_id AND model.code = src.model_code AND model.deleted = false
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
        SELECT model.id, field.id, src.required, src.sort_order, 'V457', 'V457', false, rec.tenant_id,
               model.code, src.field_code, true, true, true
        FROM dynamicbusiness.dynamic_model model
        CROSS JOIN (VALUES
            ('certificate_issued_on', true, 5),
            ('certificate_valid_from', true, 6),
            ('certificate_attachment', false, 7)
        ) AS src(field_code, required, sort_order)
        JOIN dynamicbusiness.dynamic_field field
          ON field.tenant_id = rec.tenant_id AND field.code = src.field_code AND field.deleted = false
        WHERE model.tenant_id = rec.tenant_id AND model.deleted = false
          AND model.entity_type_code = 'unit_qualification' AND model.status = 1
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
              WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                AND own.field_code = src.field_code AND own.deleted = false
          );

        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible, default_value
        )
        SELECT model.id, field.id, true, src.sort_order, 'V457', 'V457', false, rec.tenant_id,
               model.code, src.field_code, true, true, true, src.default_value
        FROM (VALUES
            ('uq-elec-intelligent', 'uq_business_scope', 20, NULL::text),
            ('uq-petro-general', 'uq_business_scope', 20, NULL),
            ('uq-mech-install', 'uq_business_scope', 20, NULL),
            ('uq-fire-facility', 'uq_business_scope', 20, NULL),
            ('uq-anticorrosion', 'uq_business_scope', 20, NULL),
            ('uq-power-transmission', 'uq_business_scope', 20, NULL),
            ('uq-design-chemical', 'uq_business_scope', 20, NULL),
            ('uq-design-oilgas', 'uq_business_scope', 20, NULL),
            ('uq-design-power', 'uq_business_scope', 20, NULL),
            ('uq-design-intelligent', 'uq_business_scope', 20, NULL),
            ('uq-safety-license', 'uq_license_scope', 20, '建筑施工')
        ) AS src(model_code, field_code, sort_order, default_value)
        JOIN dynamicbusiness.dynamic_model model
          ON model.tenant_id = rec.tenant_id AND model.code = src.model_code AND model.deleted = false
        JOIN dynamicbusiness.dynamic_field field
          ON field.tenant_id = rec.tenant_id AND field.code = src.field_code AND field.deleted = false
        WHERE NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
            WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
              AND own.field_code = src.field_code AND own.deleted = false
        );

        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible, default_value
        )
        SELECT model.id, field.id, src.required, src.sort_order, 'V457', 'V457', false, rec.tenant_id,
               model.code, src.field_code, true, true, true, src.default_value
        FROM dynamicbusiness.dynamic_model model
        CROSS JOIN (VALUES ('certificate_valid_from', true, 5, NULL::text)) AS src(field_code, required, sort_order, default_value)
        JOIN dynamicbusiness.dynamic_field field
          ON field.tenant_id = rec.tenant_id AND field.code = src.field_code AND field.deleted = false
        WHERE model.tenant_id = rec.tenant_id AND model.deleted = false
          AND model.entity_type_code = 'person_certificate'
          AND model.code <> 'MODEL-person-certificate'
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
              WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                AND own.field_code = src.field_code AND own.deleted = false
          );

        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible, default_value
        )
        SELECT model.id, field.id, false, src.sort_order, 'V457', 'V457', false, rec.tenant_id,
               model.code, src.field_code, true, true, true, src.default_value
        FROM (VALUES
            ('cert-electrician', 'certificate_job_category', 10, '电工作业'),
            ('cert-electrician', 'certificate_operation_item', 11, NULL),
            ('cert-electrician', 'certificate_initial_date', 12, NULL),
            ('cert-electrician', 'certificate_review_due', 13, NULL),
            ('cert-electrician', 'certificate_archive_no', 14, NULL),
            ('cert-welder', 'certificate_job_category', 10, '焊接与热切割作业'),
            ('cert-welder', 'certificate_operation_item', 11, NULL),
            ('cert-welder', 'certificate_initial_date', 12, NULL),
            ('cert-welder', 'certificate_review_due', 13, NULL),
            ('cert-welder', 'certificate_archive_no', 14, NULL),
            ('cert-hot-work', 'certificate_job_category', 10, '焊接与热切割作业'),
            ('cert-hot-work', 'certificate_operation_item', 11, NULL),
            ('cert-hot-work', 'certificate_initial_date', 12, NULL),
            ('cert-hot-work', 'certificate_review_due', 13, NULL),
            ('cert-hot-work', 'certificate_archive_no', 14, NULL),
            ('cert-height', 'certificate_job_category', 10, '高处作业'),
            ('cert-height', 'certificate_operation_item', 11, NULL),
            ('cert-height', 'certificate_initial_date', 12, NULL),
            ('cert-height', 'certificate_review_due', 13, NULL),
            ('cert-height', 'certificate_archive_no', 14, NULL),
            ('cert-lift-signal', 'certificate_item_code', 10, '起重机指挥（Q1）'),
            ('cert-lift-signal', 'certificate_approved_on', 11, NULL),
            ('cert-lift-signal', 'certificate_archive_no', 12, NULL),
            ('cert-confined', 'certificate_issued_on', 10, NULL),
            ('cert-lifting', 'certificate_issued_on', 10, NULL),
            ('cert-rigger', 'certificate_issued_on', 10, NULL)
        ) AS src(model_code, field_code, sort_order, default_value)
        JOIN dynamicbusiness.dynamic_model model
          ON model.tenant_id = rec.tenant_id AND model.code = src.model_code AND model.deleted = false
        JOIN dynamicbusiness.dynamic_field field
          ON field.tenant_id = rec.tenant_id AND field.code = src.field_code AND field.deleted = false
        WHERE NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
            WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
              AND own.field_code = src.field_code AND own.deleted = false
        );
    END LOOP;
END $$;

DO $$
DECLARE
    rec record;
    v_unit text;
    v_cert text;
    v_rel text;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'external_contractor'
    LOOP
        v_unit := 'ent_external_contractor_t' || rec.tenant_id::text;
        v_cert := 'ent_unit_qualification_t' || rec.tenant_id::text;
        v_rel := 'dynamic_entity_category_relation_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_unit) IS NULL
           OR to_regclass('dynamicbusiness.' || v_cert) IS NULL THEN
            CONTINUE;
        END IF;

        INSERT INTO dynamicbusiness.dynamic_category (
            parent_id, name, code, category_type_code, level, sort, status, description,
            creator, updater, deleted, tenant_id, parent_code
        )
        SELECT root.id, src.name, src.code, 'external_contractor', 2, src.sort, 1, src.name,
               'V457', 'V457', false, rec.tenant_id, root.code
        FROM (VALUES
            ('ec-cat-build', '施工单位', 1),
            ('ec-cat-design', '设计单位', 2),
            ('ec-cat-system', '系统集成单位', 3)
        ) AS src(code, name, sort)
        JOIN dynamicbusiness.dynamic_category root
          ON root.tenant_id = rec.tenant_id AND root.code = 'external_contractor_root' AND root.deleted = false
        WHERE NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category own
            WHERE own.tenant_id = rec.tenant_id AND own.code = src.code AND own.deleted = false
        );

        UPDATE dynamicbusiness.dynamic_category child
        SET tree_path = root.tree_path || child.id::text || '/',
            updater = 'V457', update_time = CURRENT_TIMESTAMP
        FROM dynamicbusiness.dynamic_category root
        WHERE child.tenant_id = rec.tenant_id AND root.tenant_id = rec.tenant_id
          AND child.parent_id = root.id AND root.code = 'external_contractor_root'
          AND child.creator = 'V457' AND child.deleted = false AND root.deleted = false
          AND (child.tree_path IS NULL OR btrim(child.tree_path) = '');

        EXECUTE format($c$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, status, custom_fields,
                creator, updater, deleted,
                credit_code, legal_representative, registered_address, economic_type,
                unit_contact, contact_phone
            )
            SELECT %s, 'external_contractor', model.id, src.name, src.code, 1, '{}'::jsonb,
                   'V457', 'V457', false,
                   src.credit_code, src.legal_person, src.address, src.economic_type,
                   src.contact, src.phone
            FROM (VALUES
                ('ent-huadong', '华东智能化工程公司', '91310000ECS000001A', '周建明', '上海市浦东新区示例路1号', '有限责任公司', '陈工', '13800000001', 'ec-cat-build'),
                ('ent-lingang', '临港石化工程公司', '91310000ECS000002A', '李建国', '上海市浦东新区示例路2号', '有限责任公司', '王工', '13800000002', 'ec-cat-build'),
                ('ent-pujiang', '浦江机电安装公司', '91310000ECS000003A', '张海', '上海市浦东新区示例路3号', '有限责任公司', '赵工', '13800000003', 'ec-cat-build'),
                ('ent-fire', '城建消防工程公司', '91310000ECS000004A', '孙强', '上海市浦东新区示例路4号', '有限责任公司', '吴工', '13800000004', 'ec-cat-build'),
                ('ent-anti', '海岸防腐保温工程公司', '91310000ECS000005A', '郑敏', '上海市浦东新区示例路5号', '有限责任公司', '冯工', '13800000005', 'ec-cat-build'),
                ('ent-jiangnan', '江南输变电工程公司', '91310000ECS000006A', '钱波', '上海市浦东新区示例路6号', '有限责任公司', '褚工', '13800000006', 'ec-cat-build'),
                ('ent-dongfang', '东方化工设计院', '91310000ECS000007A', '何清', '上海市徐汇区示例路7号', '有限责任公司', '沈工', '13800000007', 'ec-cat-design'),
                ('ent-beidian', '北电电力设计院', '91310000ECS000008A', '韩磊', '上海市徐汇区示例路8号', '有限责任公司', '杨工', '13800000008', 'ec-cat-design'),
                ('ent-huijian', '慧建智能化设计所', '91310000ECS000009A', '朱琳', '上海市徐汇区示例路9号', '有限责任公司', '秦工', '13800000009', 'ec-cat-design'),
                ('ent-shencheng', '申城系统集成公司', '91310000ECS000010A', '许宁', '上海市徐汇区示例路10号', '有限责任公司', '何工', '13800000010', 'ec-cat-system')
            ) AS src(code, name, credit_code, legal_person, address, economic_type, contact, phone, category_code)
            JOIN dynamicbusiness.dynamic_model model
              ON model.tenant_id = %s AND model.code = 'MODEL-external-contractor' AND model.deleted = false
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.%I own
                WHERE own.deleted = false AND own.code = src.code
            )
        $c$, v_unit, rec.tenant_id, rec.tenant_id, v_unit);

        IF to_regclass('dynamicbusiness.' || v_rel) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    entity_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id
                )
                SELECT entity.id, category.id, 'external_contractor', 0, 'V457', 'V457', false, %s
                FROM dynamicbusiness.%I entity
                JOIN (VALUES
                    ('ent-huadong', 'ec-cat-build'),
                    ('ent-lingang', 'ec-cat-build'),
                    ('ent-pujiang', 'ec-cat-build'),
                    ('ent-fire', 'ec-cat-build'),
                    ('ent-anti', 'ec-cat-build'),
                    ('ent-jiangnan', 'ec-cat-build'),
                    ('ent-dongfang', 'ec-cat-design'),
                    ('ent-beidian', 'ec-cat-design'),
                    ('ent-huijian', 'ec-cat-design'),
                    ('ent-shencheng', 'ec-cat-system')
                ) AS src(entity_code, category_code) ON entity.code = src.entity_code
                JOIN dynamicbusiness.dynamic_category category
                  ON category.tenant_id = %s AND category.code = src.category_code AND category.deleted = false
                WHERE entity.deleted = false
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.deleted = false AND own.tenant_id = %s
                        AND own.entity_id = entity.id AND own.category_id = category.id
                        AND own.entity_type_code = 'external_contractor'
                  )
            $c$, v_rel, rec.tenant_id, v_unit, rec.tenant_id, v_rel, rec.tenant_id);
        END IF;

        EXECUTE format(
            'UPDATE dynamicbusiness.%I SET deleted = true, updater = %L, update_time = CURRENT_TIMESTAMP WHERE deleted = false AND creator = %L AND contractor_unit_id IS NULL',
            v_cert, 'V457', 'V455');

        EXECUTE format($c$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, status, custom_fields,
                creator, updater, deleted, contractor_unit_id,
                certificate_no, certificate_issuer, certificate_issued_on, certificate_valid_from, certificate_valid_until,
                uq_grade_12, uq_grade_petro, uq_grade_design, uq_grade_design_ab, uq_grade_power,
                uq_power_class, uq_grade_cs, uq_grade_secret, uq_secret_business,
                uq_business_scope, uq_license_scope
            )
            SELECT %s, 'unit_qualification', model.id,
                   unit.name || ' · ' || model.name, src.code, 1, '{}'::jsonb,
                   'V457', 'V457', false, unit.id,
                   src.cert_no, src.issuer, src.issued_on::date, src.valid_from::date, src.valid_until::date,
                   src.grade_12, src.grade_petro, src.grade_design, src.grade_ab, src.grade_power,
                   src.power_class, src.grade_cs, src.grade_secret, src.secret_business,
                   src.business_scope, src.license_scope
            FROM (VALUES
                ('held-huadong-elec', 'ent-huadong', 'uq-elec-intelligent', '示例-电智-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2029-02-28', '一级', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '电子与智能化工程', NULL),
                ('held-huadong-safe', 'ent-huadong', 'uq-safety-license', '示例-安许-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2027-02-28', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '建筑施工'),
                ('held-lingang-petro', 'ent-lingang', 'uq-petro-general', '示例-石化-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2029-02-28', NULL, '一级', NULL, NULL, NULL, NULL, NULL, NULL, NULL, '石油化工工程施工', NULL),
                ('held-lingang-safe', 'ent-lingang', 'uq-safety-license', '示例-安许-2024-002', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2027-02-28', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '建筑施工'),
                ('held-pujiang-mech', 'ent-pujiang', 'uq-mech-install', '示例-机电-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2029-02-28', '一级', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '建筑机电安装工程', NULL),
                ('held-pujiang-safe', 'ent-pujiang', 'uq-safety-license', '示例-安许-2024-003', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2027-02-28', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '建筑施工'),
                ('held-fire', 'ent-fire', 'uq-fire-facility', '示例-消防-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2029-02-28', '一级', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '消防设施工程', NULL),
                ('held-fire-safe', 'ent-fire', 'uq-safety-license', '示例-安许-2024-004', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2027-02-28', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '建筑施工'),
                ('held-anti', 'ent-anti', 'uq-anticorrosion', '示例-防腐-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2029-02-28', '一级', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '防水防腐保温工程', NULL),
                ('held-anti-safe', 'ent-anti', 'uq-safety-license', '示例-安许-2024-005', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2027-02-28', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '建筑施工'),
                ('held-jiangnan-trans', 'ent-jiangnan', 'uq-power-transmission', '示例-输变电-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2029-02-28', '一级', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '输变电工程', NULL),
                ('held-jiangnan-install', 'ent-jiangnan', 'uq-power-license', '示例-承装-2024-001', '国家能源局华东监管局', '2024-03-01', '2024-03-01', '2030-02-28', NULL, NULL, NULL, NULL, '一级', '承装', NULL, NULL, NULL, NULL, NULL),
                ('held-jiangnan-repair', 'ent-jiangnan', 'uq-power-license', '示例-承修-2024-001', '国家能源局华东监管局', '2024-03-01', '2024-03-01', '2030-02-28', NULL, NULL, NULL, NULL, '一级', '承修', NULL, NULL, NULL, NULL, NULL),
                ('held-jiangnan-test', 'ent-jiangnan', 'uq-power-license', '示例-承试-2024-001', '国家能源局华东监管局', '2024-03-01', '2024-03-01', '2030-02-28', NULL, NULL, NULL, NULL, '一级', '承试', NULL, NULL, NULL, NULL, NULL),
                ('held-jiangnan-safe', 'ent-jiangnan', 'uq-safety-license', '示例-安许-2024-006', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2027-02-28', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '建筑施工'),
                ('held-dongfang-chem', 'ent-dongfang', 'uq-design-chemical', '示例-化工设计-2024-001', '中华人民共和国住房和城乡建设部', '2024-03-01', '2024-03-01', '2029-02-28', NULL, NULL, '甲级', NULL, NULL, NULL, NULL, NULL, NULL, '化工石化医药行业工程设计', NULL),
                ('held-dongfang-oil', 'ent-dongfang', 'uq-design-oilgas', '示例-油气设计-2024-001', '上海市住房和城乡建设管理委员会', '2024-03-01', '2024-03-01', '2029-02-28', NULL, NULL, '乙级', NULL, NULL, NULL, NULL, NULL, NULL, '石油天然气行业工程设计', NULL),
                ('held-beidian', 'ent-beidian', 'uq-design-power', '示例-电力设计-2024-001', '中华人民共和国住房和城乡建设部', '2024-03-01', '2024-03-01', '2029-02-28', NULL, NULL, '甲级', NULL, NULL, NULL, NULL, NULL, NULL, '电力行业工程设计', NULL),
                ('held-huijian', 'ent-huijian', 'uq-design-intelligent', '示例-智能化设计-2024-001', '中华人民共和国住房和城乡建设部', '2024-03-01', '2024-03-01', '2029-02-28', NULL, NULL, NULL, '甲级', NULL, NULL, NULL, NULL, NULL, '建筑智能化系统设计', NULL),
                ('held-shencheng-cs', 'ent-shencheng', 'uq-cs', '示例-CS-2024-001', '北京赛西认证有限责任公司', '2024-03-01', '2024-03-01', '2028-02-28', NULL, NULL, NULL, NULL, NULL, NULL, 'CS3', NULL, NULL, NULL, NULL),
                ('held-shencheng-secret', 'ent-shencheng', 'uq-secret-integration', '示例-涉密-2024-001', '国家保密局', '2024-03-01', '2024-03-01', '2029-02-28', NULL, NULL, NULL, NULL, NULL, NULL, NULL, '乙级', '总体集成', NULL, NULL)
            ) AS src(code, unit_code, model_code, cert_no, issuer, issued_on, valid_from, valid_until,
                      grade_12, grade_petro, grade_design, grade_ab, grade_power, power_class,
                      grade_cs, grade_secret, secret_business, business_scope, license_scope)
            JOIN dynamicbusiness.%I unit
              ON unit.deleted = false AND unit.code = src.unit_code
            JOIN dynamicbusiness.dynamic_model model
              ON model.tenant_id = %s AND model.code = src.model_code AND model.deleted = false
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.%I own
                WHERE own.deleted = false AND own.code = src.code
            )
        $c$, v_cert, rec.tenant_id, v_unit, rec.tenant_id, v_cert);

        IF to_regclass('dynamicbusiness.' || v_rel) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    entity_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id
                )
                SELECT entity.id, category.id, 'unit_qualification', 0, 'V457', 'V457', false, %s
                FROM dynamicbusiness.%I entity
                JOIN dynamicbusiness.dynamic_model model
                  ON model.id = entity.model_id AND model.tenant_id = %s AND model.deleted = false
                JOIN dynamicbusiness.dynamic_category category
                  ON category.tenant_id = %s AND category.code = model.code
                 AND category.category_type_code = 'unit_qualification' AND category.deleted = false
                WHERE entity.deleted = false AND entity.creator = 'V457'
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.deleted = false AND own.tenant_id = %s
                        AND own.entity_id = entity.id AND own.category_id = category.id
                        AND own.entity_type_code = 'unit_qualification'
                  )
            $c$, v_rel, rec.tenant_id, v_cert, rec.tenant_id, rec.tenant_id, v_rel, rec.tenant_id);
        END IF;
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v457_field(bigint, text, text, text, text);
