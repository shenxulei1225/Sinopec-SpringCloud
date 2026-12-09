-- 许可证类型单独成目录。标准作业和作业许可改为引用它，不再手写种类。
-- 每种类型有自己的维护表单。动火、受限空间、吊装只在目录第一次建立时写入。
SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v355_field(
    p_tenant bigint, p_code text, p_name text, p_type text, p_provider text, p_options text
) RETURNS bigint
LANGUAGE plpgsql
AS $$
DECLARE
    v_id bigint;
    v_src bigint;
BEGIN
    SELECT id INTO v_id FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND code = p_code AND deleted = false ORDER BY id LIMIT 1;
    IF v_id IS NOT NULL THEN
        UPDATE dynamicbusiness.dynamic_field
        SET name = p_name, type = p_type, description = p_name,
            provider_code = p_provider, options = p_options,
            updater = 'V355', update_time = CURRENT_TIMESTAMP
        WHERE id = v_id;
        RETURN v_id;
    END IF;
    SELECT id INTO v_src FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND deleted = false ORDER BY id LIMIT 1;
    IF v_src IS NULL THEN
        RETURN NULL;
    END IF;
    CREATE TEMP TABLE v355_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v355_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code, name = p_name, type = p_type, description = p_name,
        provider_code = p_provider, options = p_options,
        creator = 'V355', create_time = CURRENT_TIMESTAMP,
        updater = 'V355', update_time = CURRENT_TIMESTAMP,
        deleted = false, tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v355_field;
    SELECT id INTO v_id FROM v355_field;
    DROP TABLE v355_field;
    RETURN v_id;
END;
$$;

DO $$
DECLARE
    rec record;
    spec record;
    seed record;
    v_field bigint;
    v_table text;
    v_group text;
    v_model bigint;
    v_category bigint;
    v_entity bigint;
    v_src_data bigint;
    v_src_model bigint;
    v_data bigint;
    v_model_layout bigint;
    v_row record;
    v_props bigint;
    v_rel record;
    v_form jsonb;
    range_options text := '[{"label":"动火","value":"动火"},{"label":"受限空间","value":"受限空间"},{"label":"吊装","value":"吊装"},{"label":"高处","value":"高处"},{"label":"焊接","value":"焊接"}]';
BEGIN
    UPDATE dynamicbusiness.dynamic_entity_type_base_field
    SET deleted = true, updater = 'V355', update_time = CURRENT_TIMESTAMP
    WHERE deleted = false AND field_code IN ('permit_kind_marks', 'permit_kind', 'required_permit_kinds');
    UPDATE dynamicbusiness.dynamic_model_field_assignment
    SET deleted = true, updater = 'V355', update_time = CURRENT_TIMESTAMP
    WHERE deleted = false AND field_code IN ('permit_kind_marks', 'permit_kind', 'required_permit_kinds');

    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'work_permit'
    LOOP
        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I DROP COLUMN IF EXISTS permit_kind_marks', v_table);

        SELECT group_name INTO v_group
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'work_permit' AND deleted = false
        ORDER BY id LIMIT 1;

        v_table := 'ent_permit_type_t' || rec.tenant_id::text;
        EXECUTE format('CREATE SEQUENCE IF NOT EXISTS dynamicbusiness.%I', v_table || '_id_seq');
        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigint PRIMARY KEY DEFAULT nextval(%L),
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'permit_type',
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
                type_note text,
                required_certificate_range varchar(100)
            )$c$, v_table, 'dynamicbusiness.' || v_table || '_id_seq', rec.tenant_id::text);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS type_note text', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS required_certificate_range varchar(100)', v_table);

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'permit_type' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'permit_type', '许可证类型', '可以单独办理的一种许可证', '许可证类型',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V355', 'V355', false, rec.tenant_id, v_group, 'NATIVE', 'MULTI';
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model
            WHERE tenant_id = rec.tenant_id AND code = 'MODEL-permit-type' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_model (
                code, name, entity_type_code, description, status, sort,
                creator, updater, deleted, tenant_id, governance_status
            ) VALUES (
                'MODEL-permit-type', '许可证类型', 'permit_type', '许可证类型', 1, 0,
                'V355', 'V355', false, rec.tenant_id, 'COMPANY'
            );
        END IF;

        PERFORM dynamicbusiness.v355_field(rec.tenant_id, 'type_note', '说明', 'LONG_TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v355_field(
            rec.tenant_id, 'required_certificate_range', '要求的证书范围', 'ENUM', NULL, range_options);
        PERFORM dynamicbusiness.v355_field(
            rec.tenant_id, 'permit_type_ids', '需要的许可证类型', 'ENTITY_REF_MULTI',
            'dynamic-entity:permit_type', NULL);
        PERFORM dynamicbusiness.v355_field(
            rec.tenant_id, 'required_permit_type_ids', '选用的许可证类型', 'ENTITY_REF_MULTI',
            'dynamic-entity:permit_type', NULL);
        PERFORM dynamicbusiness.v355_field(
            rec.tenant_id, 'permit_type_id', '许可证类型', 'ENTITY_REF',
            'dynamic-entity:permit_type', NULL);

        v_table := 'ent_work_permit_t' || rec.tenant_id::text;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS permit_type_id bigint', v_table);

        FOR spec IN
            SELECT * FROM (VALUES
                ('permit_type', 'type_note', '说明', 'LONG_TEXT', false, 1),
                ('permit_type', 'required_certificate_range', '要求的证书范围', 'ENUM', true, 2),
                ('standard_work', 'permit_type_ids', '需要的许可证类型', 'REF_Multi', false, 2),
                ('repair_scheme', 'required_permit_type_ids', '选用的许可证类型', 'REF_Multi', false, 21),
                ('work_permit', 'permit_type_id', '许可证类型', 'REF', true, 20)
            ) AS t(catalog, field_code, field_name, data_type, required, sort_order)
        LOOP
            SELECT id INTO v_field FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = spec.field_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_field IS NULL THEN
                CONTINUE;
            END IF;
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                WHERE tenant_id = rec.tenant_id AND entity_type_code = spec.catalog
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    spec.catalog, spec.field_code, spec.field_name, spec.data_type, spec.required,
                    spec.field_name, spec.sort_order, 1, 'V355', 'V355', rec.tenant_id, v_field,
                    false, true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT model.id, v_field, spec.required, spec.sort_order, 'V355', 'V355', false, rec.tenant_id,
                   model.code, spec.field_code, true, true, true
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id AND model.entity_type_code = spec.catalog
              AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category_type
            WHERE tenant_id = rec.tenant_id AND category_type_code = 'permit_type' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category_type (
                category_type_code, name, description, status, tenant_id, creator, updater, deleted,
                category_mode, entity_association_mode
            ) VALUES (
                'permit_type', '许可证类型', '数据类型「许可证类型」默认分类',
                1, rec.tenant_id, 'V355', 'V355', false, 'SIMPLE', 'MULTI'
            );
        END IF;
        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'permit_type_root' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                NULL, '许可证类型', 'permit_type_root', 'permit_type', 1, 1, 1, '许可证类型',
                'V355', 'V355', false, rec.tenant_id, NULL
            );
        END IF;

        SELECT id INTO v_model FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-permit-type' AND deleted = false
        ORDER BY id LIMIT 1;
        SELECT id INTO v_category FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'permit_type_root' AND deleted = false
        ORDER BY id LIMIT 1;

        INSERT INTO dynamicbusiness.dynamic_model_category_relation (
            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
            model_code, category_code)
        SELECT v_model, v_category, 'permit_type', 1, 'V355', 'V355', false, rec.tenant_id,
               'MODEL-permit-type', 'permit_type_root'
        WHERE v_model IS NOT NULL AND v_category IS NOT NULL
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
              WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                AND own.model_code = 'MODEL-permit-type' AND own.category_code = 'permit_type_root'
          );
        EXECUTE format($c$
            INSERT INTO dynamicbusiness.%I (
                model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                model_code, category_code)
            SELECT %s, %s, 'permit_type', 1, 'V355', 'V355', false, %s,
                   'MODEL-permit-type', 'permit_type_root'
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.%I own
                WHERE own.deleted = false AND own.model_code = 'MODEL-permit-type'
                  AND own.category_code = 'permit_type_root'
            )
        $c$, 'dynamic_model_category_relation_t' || rec.tenant_id::text,
             v_model, v_category, rec.tenant_id::text,
             'dynamic_model_category_relation_t' || rec.tenant_id::text);

        FOR seed IN
            SELECT * FROM (VALUES
                ('permit-type-hot-work', '动火', '动火', 1),
                ('permit-type-confined', '受限空间', '受限空间', 2),
                ('permit-type-lifting', '吊装', '吊装', 3)
            ) AS t(code, name, cert_range, sort_no)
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
                        required_certificate_range, creator, updater, deleted)
                    VALUES ($1, 'permit_type', $2, $3, $4, $5, 1, $6, 'V355', 'V355', false)
                    RETURNING id
                $c$, 'ent_permit_type_t' || rec.tenant_id::text)
                INTO v_entity
                USING rec.tenant_id, v_model, seed.name, seed.code, seed.sort_no, seed.cert_range;
            END IF;
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    entity_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id)
                SELECT $1, $2, 'permit_type', $3, 'V355', 'V355', false, $4
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.entity_id = $1 AND own.category_id = $2
                )
            $c$, 'dynamic_entity_category_relation_t' || rec.tenant_id::text,
                 'dynamic_entity_category_relation_t' || rec.tenant_id::text)
            USING v_entity, v_category, seed.sort_no, rec.tenant_id;
        END LOOP;

        SELECT COALESCE(jsonb_agg(jsonb_build_object(
            'sort', src.sort_order,
            'label', src.field_name,
            'fieldId', src.library_field_id,
            'fieldKey', src.field_code,
            'renderAs', CASE
                WHEN src.field_code = 'name' THEN 'input'
                WHEN src.data_type IN ('LONG_TEXT') THEN 'textarea'
                WHEN src.data_type = 'ENUM' THEN 'select'
                WHEN src.data_type IN ('REF', 'ENTITY_REF') THEN 'ref-picker'
                WHEN src.data_type IN ('REF_Multi', 'ENTITY_REF_MULTI') THEN 'ref-picker-multi'
                ELSE 'input'
            END,
            'required', src.required,
            'baseField', true,
            'fieldCode', src.field_code,
            'fieldName', src.field_name,
            'fieldType', CASE
                WHEN src.data_type IN ('REF', 'ENTITY_REF') THEN 'ENTITY_REF'
                WHEN src.data_type IN ('REF_Multi', 'ENTITY_REF_MULTI') THEN 'ENTITY_REF_MULTI'
                ELSE src.data_type
            END,
            'groupName', '基础信息',
            'editVisible', true,
            'createVisible', true,
            'detailVisible', true,
            'groupSortOrder', 0,
            'valueShape', CASE WHEN src.data_type IN ('REF_Multi', 'ENTITY_REF_MULTI') THEN 'array' ELSE NULL END,
            'targetEntityTypeCode', CASE
                WHEN src.field_code IN ('permit_type_ids', 'required_permit_type_ids', 'permit_type_id') THEN 'permit_type'
                ELSE NULL
            END,
            'optionsSource', CASE WHEN src.data_type = 'ENUM' THEN jsonb_build_object('kind', 'static', 'options', range_options::jsonb) ELSE NULL END
        ) ORDER BY src.sort_order), '[]'::jsonb)
        INTO v_form
        FROM (
            SELECT  -100 AS sort_order, '名称' AS field_name, NULL::bigint AS library_field_id,
                   'name' AS field_code, 'TEXT' AS data_type, true AS required
            UNION ALL
            SELECT b.sort_order, b.field_name, b.library_field_id, b.field_code, b.data_type, b.required
            FROM dynamicbusiness.dynamic_entity_type_base_field b
            WHERE b.tenant_id = rec.tenant_id AND b.entity_type_code = 'permit_type' AND b.deleted = false
        ) src;
        INSERT INTO dynamicbusiness.model_crud_form_definition (
            entity_type_code, model_id, crud_form_fields, version, creator, updater, deleted, tenant_id)
        SELECT 'permit_type', v_model, jsonb_build_object('modelId', v_model, 'baseFieldDefs', v_form),
               1, 'V355', 'V355', false, rec.tenant_id
        WHERE v_model IS NOT NULL
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.model_crud_form_definition own
              WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                AND own.entity_type_code = 'permit_type' AND own.model_id = v_model
          );

        DELETE FROM dynamicbusiness.model_crud_form_definition
        WHERE tenant_id = rec.tenant_id AND deleted = false
          AND entity_type_code IN ('standard_work', 'work_permit', 'repair_scheme');

        SELECT data_layout_id, model_layout_id INTO v_src_data, v_src_model
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_src_data IS NOT NULL AND EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'permit_type' AND deleted = false
              AND data_layout_id IS NULL
        ) THEN
            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '数据页签·permit_type', false, source_template_id, 'V355', 'V355', false, rec.tenant_id, settings_json
            FROM dynamicbusiness.dm_workbench_layout WHERE id = v_src_data
            RETURNING id INTO v_data;
            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '模型管理·permit_type', false, source_template_id, 'V355', 'V355', false, rec.tenant_id, settings_json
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
                           replace(replace(props::text, 'standard_work', 'permit_type'), '标准作业', '许可证类型')::jsonb,
                           props_override, name, status, sort, description,
                           'V355', 'V355', false, rec.tenant_id
                    FROM platformresource.pr_component_props WHERE id = v_row.props_id
                    RETURNING id INTO v_props;
                END IF;
                INSERT INTO dynamicbusiness.dm_data_tab_layout (
                    tenant_id, entity_type_code, column_kind, tab_id, props_id, enabled,
                    column_meta, creator, updater, deleted, layout_id)
                VALUES (
                    rec.tenant_id, 'permit_type', v_row.column_kind, v_row.tab_id, v_props, v_row.enabled,
                    replace(replace(COALESCE(v_row.column_meta::text, '{}'), 'standard_work', 'permit_type'), '标准作业', '许可证类型')::jsonb,
                    'V355', 'V355', false,
                    CASE WHEN v_row.layout_id = v_src_data THEN v_data ELSE v_model_layout END);
            END LOOP;
            FOR v_rel IN
                SELECT * FROM dynamicbusiness.dm_data_tab_column_relation
                WHERE layout_id IN (v_src_data, v_src_model) AND deleted = false
            LOOP
                INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
                    entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
                    from_type_code, to_type_code, relation_meta, creator, updater, deleted, tenant_id, layout_id)
                VALUES (
                    'permit_type', v_rel.edge_id, v_rel.from_column_identity, v_rel.to_column_identity,
                    v_rel.relation_kind,
                    replace(v_rel.from_type_code, 'standard_work', 'permit_type'),
                    replace(v_rel.to_type_code, 'standard_work', 'permit_type'),
                    v_rel.relation_meta, 'V355', 'V355', false, rec.tenant_id,
                    CASE WHEN v_rel.layout_id = v_src_data THEN v_data ELSE v_model_layout END);
            END LOOP;
            UPDATE dynamicbusiness.dynamic_entity_type
            SET data_layout_id = v_data, model_layout_id = v_model_layout,
                updater = 'V355', update_time = CURRENT_TIMESTAMP
            WHERE tenant_id = rec.tenant_id AND code = 'permit_type' AND deleted = false;
        END IF;
    END LOOP;
END $$;

UPDATE dynamicbusiness.dynamic_operation
SET criteria = criteria || '[{"rule":"required","field":"permit_type_id","message":"请选择许可证类型"}]'::jsonb,
    updater = 'V355', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND entity_type_code = 'work_permit' AND operation_code = 'create'
  AND criteria::text NOT LIKE '%permit_type_id%';

UPDATE dynamicbusiness.tenant_capability_pack
SET opened_page_codes = CASE
        WHEN opened_page_codes IS NULL OR btrim(opened_page_codes) = '' THEN 'work-permit-type'
        WHEN opened_page_codes NOT LIKE '%work-permit-type%' THEN opened_page_codes || ',work-permit-type'
        ELSE opened_page_codes
    END,
    updater = 'V355', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND pack_code = 'work-management'
  AND (opened_page_codes IS NULL OR opened_page_codes NOT LIKE '%work-permit-type%');

INSERT INTO dynamicbusiness.dynamic_page_role_grant (
    role_id, page_code, action, tenant_id, creator, updater, deleted)
SELECT r.id, p.page_code, p.action, r.tenant_id, 'V355', 'V355', false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'work-management' AND pack.deleted = false
CROSS JOIN (VALUES ('work-permit-type', 'view'), ('work-permit-type', 'maintain')) AS p(page_code, action)
WHERE r.deleted = false AND r.code = 'tenant_admin'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_page_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.page_code = p.page_code AND own.action = p.action AND own.deleted = false);

INSERT INTO dynamicbusiness.dynamic_catalog_role_grant (
    role_id, registry_code, operation, creator, updater, tenant_id, subject, deleted)
SELECT r.id, 'permit_type', op.operation, 'V355', 'V355', r.tenant_id, sub.subject, false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'work-management' AND pack.deleted = false
CROSS JOIN (VALUES ('category'), ('model'), ('entity'), ('detail')) AS sub(subject)
CROSS JOIN (VALUES ('query'), ('create'), ('update'), ('delete')) AS op(operation)
WHERE r.deleted = false AND r.code = 'tenant_admin'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type e
      WHERE e.tenant_id = r.tenant_id AND e.code = 'permit_type' AND e.deleted = false)
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_catalog_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.registry_code = 'permit_type' AND own.subject = sub.subject
        AND own.operation = op.operation AND own.deleted = false);

INSERT INTO dynamicbusiness.tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted)
SELECT parent.tenant_id, parent.id, '许可证类型', 'work-permit-type', 0, 'V355', 'V355', false
FROM dynamicbusiness.tenant_portal_menu parent
WHERE parent.deleted = false AND parent.parent_id IS NULL
  AND parent.page_code IS NULL AND parent.title = '作业管理'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_portal_menu own
      WHERE own.tenant_id = parent.tenant_id AND own.deleted = false
        AND own.page_code = 'work-permit-type');

DROP FUNCTION dynamicbusiness.v355_field(bigint, text, text, text, text, text);
