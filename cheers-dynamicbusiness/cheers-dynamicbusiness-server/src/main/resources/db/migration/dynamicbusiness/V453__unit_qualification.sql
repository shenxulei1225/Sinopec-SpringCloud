-- 单位资质单独成册。型号是资质类型，等级写在型号上。
-- 人员证书仍在人员资质。本脚本不改人员资质，也不在打开页面时补资质。
SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v453_options(VARIADIC p_labels text[])
RETURNS text
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT COALESCE(
        (SELECT json_agg(json_build_object('label', label, 'value', label) ORDER BY ord)::text
         FROM unnest(p_labels) WITH ORDINALITY AS item(label, ord)),
        '[]');
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v453_field(
    p_tenant bigint,
    p_code text,
    p_name text,
    p_type text,
    p_provider text,
    p_options text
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
        IF p_options IS NOT NULL THEN
            UPDATE dynamicbusiness.dynamic_field
            SET name = p_name, type = p_type, description = p_name,
                provider_code = COALESCE(p_provider, provider_code),
                options = p_options, updater = 'V453', update_time = CURRENT_TIMESTAMP
            WHERE id = v_id;
        END IF;
        RETURN v_id;
    END IF;

    SELECT id INTO v_src
    FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND deleted = false
    ORDER BY id LIMIT 1;
    IF v_src IS NULL THEN
        RETURN NULL;
    END IF;

    CREATE TEMP TABLE v453_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v453_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code,
        name = p_name,
        type = p_type,
        description = p_name,
        provider_code = p_provider,
        options = p_options,
        creator = 'V453',
        create_time = CURRENT_TIMESTAMP,
        updater = 'V453',
        update_time = CURRENT_TIMESTAMP,
        deleted = false,
        tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v453_field;
    SELECT id INTO v_id FROM v453_field;
    DROP TABLE v453_field;
    RETURN v_id;
END;
$$;

DO $$
DECLARE
    rec record;
    spec record;
    model_spec record;
    v_field bigint;
    v_table text;
    v_group text;
    v_model bigint;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'external_contractor'
    LOOP
        SELECT group_name INTO v_group
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'external_contractor' AND deleted = false
        ORDER BY id LIMIT 1;

        v_table := 'ent_unit_qualification_t' || rec.tenant_id::text;
        EXECUTE format('CREATE SEQUENCE IF NOT EXISTS dynamicbusiness.%I', v_table || '_id_seq');
        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigint PRIMARY KEY DEFAULT nextval(%L),
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'unit_qualification',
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
                contractor_unit_id bigint,
                certificate_no varchar(255),
                certificate_issuer varchar(255),
                certificate_valid_until date,
                uq_grade_12 varchar(64),
                uq_grade_petro varchar(64),
                uq_grade_design varchar(64),
                uq_grade_design_ab varchar(64),
                uq_grade_power varchar(64),
                uq_power_class varchar(64),
                uq_grade_cs varchar(64),
                uq_grade_secret varchar(64),
                uq_secret_business varchar(64)
            )$c$, v_table, 'dynamicbusiness.' || v_table || '_id_seq', rec.tenant_id::text);

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'unit_qualification' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'unit_qualification', '单位资质', '外部施工单位持有的单位证',
                   '单位资质',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V453', 'V453', false, rec.tenant_id, v_group, 'NATIVE', 'MULTI';
        END IF;

        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'contractor_unit_id', '所属施工单位', 'ENTITY_REF', 'dynamic-entity:external_contractor', NULL);
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'certificate_no', '证书编号', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'certificate_issuer', '发证机关', 'TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'certificate_valid_until', '到期日', 'DATE', NULL, NULL);
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_grade_12', '等级', 'ENUM', NULL, dynamicbusiness.v453_options('一级', '二级'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_grade_petro', '等级', 'ENUM', NULL, dynamicbusiness.v453_options('特级', '一级', '二级'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_grade_design', '等级', 'ENUM', NULL, dynamicbusiness.v453_options('甲级', '乙级', '丙级'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_grade_design_ab', '等级', 'ENUM', NULL, dynamicbusiness.v453_options('甲级', '乙级'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_grade_power', '等级', 'ENUM', NULL, dynamicbusiness.v453_options('一级', '二级', '三级', '二级（110千伏以下）', '三级（10千伏以下）'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_power_class', '许可类别', 'ENUM', NULL, dynamicbusiness.v453_options('承装', '承修', '承试'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_grade_cs', '能力等级', 'ENUM', NULL, dynamicbusiness.v453_options('CS1', 'CS2', 'CS3', 'CS4', 'CS5'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_grade_secret', '等级', 'ENUM', NULL, dynamicbusiness.v453_options('甲级', '乙级'));
        PERFORM dynamicbusiness.v453_field(rec.tenant_id, 'uq_secret_business', '业务种类', 'ENUM', NULL, dynamicbusiness.v453_options('总体集成', '系统咨询', '软件开发', '安防监控', '屏蔽室建设', '运行维护', '数据恢复', '工程监理'));

        FOR spec IN
            SELECT * FROM (VALUES
                ('contractor_unit_id', '所属施工单位', 'REF', true, 1),
                ('certificate_no', '证书编号', 'TEXT', true, 2),
                ('certificate_issuer', '发证机关', 'TEXT', true, 3),
                ('certificate_valid_until', '到期日', 'DATE', true, 4),
                ('uq_grade_12', '等级', 'TEXT', false, 10),
                ('uq_grade_petro', '等级', 'TEXT', false, 11),
                ('uq_grade_design', '等级', 'TEXT', false, 12),
                ('uq_grade_design_ab', '等级', 'TEXT', false, 13),
                ('uq_grade_power', '等级', 'TEXT', false, 14),
                ('uq_power_class', '许可类别', 'TEXT', false, 15),
                ('uq_grade_cs', '能力等级', 'TEXT', false, 16),
                ('uq_grade_secret', '等级', 'TEXT', false, 17),
                ('uq_secret_business', '业务种类', 'TEXT', false, 18)
            ) AS t(field_code, field_name, data_type, required, sort_order)
        LOOP
            SELECT id INTO v_field
            FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = spec.field_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_field IS NULL THEN
                CONTINUE;
            END IF;
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'unit_qualification'
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'unit_qualification', spec.field_code, spec.field_name, spec.data_type, spec.required,
                    spec.field_name, spec.sort_order, 1, 'V453', 'V453', rec.tenant_id, v_field,
                    false, false, false
                );
            END IF;
        END LOOP;

        FOR model_spec IN
            SELECT * FROM (VALUES
                ('uq-elec-intelligent', '电子与智能化工程专业承包', 1),
                ('uq-petro-general', '石油化工工程施工总承包', 2),
                ('uq-mech-install', '建筑机电安装工程专业承包', 3),
                ('uq-fire-facility', '消防设施工程专业承包', 4),
                ('uq-anticorrosion', '防水防腐保温工程专业承包', 5),
                ('uq-power-transmission', '输变电工程专业承包', 6),
                ('uq-safety-license', '安全生产许可证', 7),
                ('uq-design-chemical', '化工石化医药行业工程设计', 8),
                ('uq-design-oilgas', '石油天然气行业工程设计', 9),
                ('uq-design-power', '电力行业工程设计', 10),
                ('uq-design-intelligent', '建筑智能化系统设计专项', 11),
                ('uq-power-license', '承装（修、试）电力设施许可证', 12),
                ('uq-cs', '信息系统建设和服务能力等级', 13),
                ('uq-secret-integration', '涉密信息系统集成资质', 14)
            ) AS t(code, name, sort)
        LOOP
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model
                WHERE tenant_id = rec.tenant_id AND code = model_spec.code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_model (
                    code, name, entity_type_code, description, status, sort,
                    creator, updater, deleted, tenant_id, governance_status
                ) VALUES (
                    model_spec.code, model_spec.name, 'unit_qualification', model_spec.name, 1, model_spec.sort,
                    'V453', 'V453', false, rec.tenant_id, 'COMPANY'
                );
            END IF;
        END LOOP;

        FOR spec IN
            SELECT model.code AS model_code, model.id AS model_id, field_row.field_code, field_row.required, field_row.sort_order, field_row.target_type
            FROM dynamicbusiness.dynamic_model model
            JOIN (VALUES
                ('contractor_unit_id', true, 1, 'external_contractor'::text),
                ('certificate_no', true, 2, NULL::text),
                ('certificate_issuer', true, 3, NULL::text),
                ('certificate_valid_until', true, 4, NULL::text)
            ) AS field_row(field_code, required, sort_order, target_type) ON true
            WHERE model.tenant_id = rec.tenant_id
              AND model.entity_type_code = 'unit_qualification'
              AND model.deleted = false
        LOOP
            SELECT id INTO v_field
            FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = spec.field_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_field IS NULL THEN
                CONTINUE;
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible, target_entity_type
            )
            SELECT spec.model_id, v_field, spec.required, spec.sort_order, 'V453', 'V453', false, rec.tenant_id,
                   spec.model_code, spec.field_code, true, true, true, spec.target_type
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                WHERE own.tenant_id = rec.tenant_id AND own.model_id = spec.model_id
                  AND own.field_code = spec.field_code AND own.deleted = false
            );
        END LOOP;

        FOR spec IN
            SELECT * FROM (VALUES
                ('uq-elec-intelligent', 'uq_grade_12', 10),
                ('uq-mech-install', 'uq_grade_12', 10),
                ('uq-fire-facility', 'uq_grade_12', 10),
                ('uq-anticorrosion', 'uq_grade_12', 10),
                ('uq-power-transmission', 'uq_grade_12', 10),
                ('uq-petro-general', 'uq_grade_petro', 10),
                ('uq-design-chemical', 'uq_grade_design', 10),
                ('uq-design-oilgas', 'uq_grade_design', 10),
                ('uq-design-power', 'uq_grade_design', 10),
                ('uq-design-intelligent', 'uq_grade_design_ab', 10),
                ('uq-power-license', 'uq_power_class', 10),
                ('uq-power-license', 'uq_grade_power', 11),
                ('uq-cs', 'uq_grade_cs', 10),
                ('uq-secret-integration', 'uq_grade_secret', 10),
                ('uq-secret-integration', 'uq_secret_business', 11)
            ) AS t(model_code, field_code, sort_order)
        LOOP
            SELECT id INTO v_model
            FROM dynamicbusiness.dynamic_model
            WHERE tenant_id = rec.tenant_id AND code = spec.model_code AND deleted = false
            ORDER BY id LIMIT 1;
            SELECT id INTO v_field
            FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = spec.field_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_model IS NULL OR v_field IS NULL THEN
                CONTINUE;
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT v_model, v_field, true, spec.sort_order, 'V453', 'V453', false, rec.tenant_id,
                   spec.model_code, spec.field_code, true, true, true
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                WHERE own.tenant_id = rec.tenant_id AND own.model_id = v_model
                  AND own.field_code = spec.field_code AND own.deleted = false
            );
        END LOOP;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category_type
            WHERE tenant_id = rec.tenant_id AND category_type_code = 'unit_qualification' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category_type (
                category_type_code, name, description, status, tenant_id, creator, updater, deleted,
                category_mode, entity_association_mode
            ) VALUES (
                'unit_qualification', '单位资质', '数据类型「单位资质」默认分类',
                1, rec.tenant_id, 'V453', 'V453', false, 'SIMPLE', 'MULTI'
            );
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'unit_qualification_root' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                NULL, '单位资质', 'unit_qualification_root', 'unit_qualification', 1, 1, 1,
                '单位资质', 'V453', 'V453', false, rec.tenant_id, NULL
            );
        END IF;

        UPDATE dynamicbusiness.dynamic_category
        SET tree_path = '/' || id::text || '/', updater = 'V453', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND code = 'unit_qualification_root' AND deleted = false
          AND (tree_path IS NULL OR btrim(tree_path) = '');

        UPDATE dynamicbusiness.dynamic_category_type t
        SET top_level_category_id = c.id, updater = 'V453', update_time = CURRENT_TIMESTAMP
        FROM dynamicbusiness.dynamic_category c
        WHERE t.tenant_id = rec.tenant_id AND c.tenant_id = rec.tenant_id
          AND t.category_type_code = 'unit_qualification' AND c.code = 'unit_qualification_root'
          AND t.deleted = false AND c.deleted = false
          AND t.top_level_category_id IS NULL;
    END LOOP;
END $$;

INSERT INTO dynamicbusiness.dynamic_model_category_relation (
    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
    model_code, category_code
)
SELECT model.id, category.id, model.entity_type_code, model.sort,
       'V453', 'V453', false, model.tenant_id, model.code, category.code
FROM dynamicbusiness.dynamic_model model
JOIN dynamicbusiness.dynamic_category category
  ON category.tenant_id = model.tenant_id
 AND category.code = 'unit_qualification_root'
 AND category.deleted = false
WHERE model.deleted = false
  AND model.entity_type_code = 'unit_qualification'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
      WHERE own.tenant_id = model.tenant_id
        AND own.model_code = model.code
        AND own.category_code = category.code
        AND own.deleted = false
  );

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, shared_shape_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id
)
SELECT 'unit_qualification', '', op.operation_code, op.operation_name, '', '', '',
       '[]'::jsonb, '[]'::jsonb, $criteria$[
{"rule":"required","field":"contractor_unit_id","message":"请先选择外部施工单位"},
{"rule":"reference_exists","field":"contractor_unit_id","catalog":"external_contractor","message":"所选外部施工单位不存在"},
{"rule":"unique","fields":["model_id","contractor_unit_id","uq_grade_12","uq_grade_petro","uq_grade_design","uq_grade_design_ab","uq_grade_power","uq_power_class","uq_grade_cs","uq_grade_secret","uq_secret_business"],"activeDateField":"certificate_valid_until","message":"这家单位已经有一张未过期的同种资质。换证时先把旧证到期日改到已过期"}
]$criteria$::jsonb,
       '[]'::jsonb, '', 'work-external-contractor', 'maintain', op.sort_no,
       'V453', 'V453', tenant.tenant_id
FROM (
    SELECT DISTINCT tenant_id
    FROM dynamicbusiness.dynamic_entity_type
    WHERE deleted = false AND code = 'unit_qualification'
) AS tenant
CROSS JOIN (VALUES ('create', '新建', 0), ('update', '修改', 1)) AS op(operation_code, operation_name, sort_no)
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_operation own
    WHERE own.deleted = false AND own.tenant_id = tenant.tenant_id
      AND own.entity_type_code = 'unit_qualification' AND own.operation_code = op.operation_code
      AND COALESCE(own.shared_shape_code, '') = ''
);

INSERT INTO dynamicbusiness.dynamic_catalog_role_grant (
    role_id, registry_code, operation, creator, updater, tenant_id, subject, deleted
)
SELECT r.id, 'unit_qualification', op.operation, 'V453', 'V453', r.tenant_id, sub.subject, false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'work-management' AND pack.deleted = false
CROSS JOIN (VALUES ('category'), ('model'), ('entity'), ('detail')) AS sub(subject)
CROSS JOIN (VALUES ('query'), ('create'), ('update'), ('delete')) AS op(operation)
WHERE r.deleted = false
  AND r.code = 'tenant_admin'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type e
      WHERE e.tenant_id = r.tenant_id AND e.code = 'unit_qualification' AND e.deleted = false
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_catalog_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.registry_code = 'unit_qualification' AND own.subject = sub.subject
        AND own.operation = op.operation AND own.deleted = false
  );

DROP FUNCTION dynamicbusiness.v453_field(bigint, text, text, text, text, text);
DROP FUNCTION dynamicbusiness.v453_options(VARIADIC text[]);
