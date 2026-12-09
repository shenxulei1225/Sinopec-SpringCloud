-- 标准作业目录，以及方案选用、按种类办许可、现场记录挂许可。
-- 只给已经有作业许可的租户建。目录已经在时不插第二份。
SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v354_field(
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
        RETURN v_id;
    END IF;
    SELECT id INTO v_src
    FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND deleted = false
    ORDER BY id LIMIT 1;
    IF v_src IS NULL THEN
        RETURN NULL;
    END IF;
    CREATE TEMP TABLE v354_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v354_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code,
        name = p_name,
        type = p_type,
        description = p_name,
        provider_code = p_provider,
        options = p_options,
        creator = 'V354',
        create_time = CURRENT_TIMESTAMP,
        updater = 'V354',
        update_time = CURRENT_TIMESTAMP,
        deleted = false,
        tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v354_field;
    SELECT id INTO v_id FROM v354_field;
    DROP TABLE v354_field;
    RETURN v_id;
END;
$$;

DO $$
DECLARE
    rec record;
    spec record;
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
    kind_options text := '[{"label":"动火","value":"动火"},{"label":"受限空间","value":"受限空间"},{"label":"吊装","value":"吊装"}]';
BEGIN
    FOR rec IN
        SELECT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'work_permit'
    LOOP
        SELECT group_name INTO v_group
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'work_permit' AND deleted = false
        ORDER BY id LIMIT 1;

        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        EXECUTE format('CREATE SEQUENCE IF NOT EXISTS dynamicbusiness.%I', v_table || '_id_seq');
        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigint PRIMARY KEY DEFAULT nextval(%L),
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'standard_work',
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
                work_content text,
                permit_kind_marks varchar(255)
            )$c$, v_table, 'dynamicbusiness.' || v_table || '_id_seq', rec.tenant_id::text);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS work_content text', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS permit_kind_marks varchar(255)', v_table);

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'standard_work' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'standard_work', '标准作业', '事先建好、供抢修方案选用的作业', '标准作业',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V354', 'V354', false, rec.tenant_id, v_group, 'NATIVE', 'MULTI';
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model
            WHERE tenant_id = rec.tenant_id AND code = 'MODEL-standard-work' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_model (
                code, name, entity_type_code, description, status, sort,
                creator, updater, deleted, tenant_id, governance_status
            ) VALUES (
                'MODEL-standard-work', '标准作业', 'standard_work', '标准作业', 1, 0,
                'V354', 'V354', false, rec.tenant_id, 'COMPANY'
            );
        END IF;

        PERFORM dynamicbusiness.v354_field(rec.tenant_id, 'work_content', '作业内容', 'LONG_TEXT', NULL, NULL);
        PERFORM dynamicbusiness.v354_field(
            rec.tenant_id, 'permit_kind_marks', '需要的许可种类', 'TEXT', NULL,
            NULL);

        FOR spec IN
            SELECT * FROM (VALUES
                ('work_content', '作业内容', 'LONG_TEXT', false, 1),
                ('permit_kind_marks', '需要的许可种类', 'TEXT', false, 2)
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
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'standard_work'
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'standard_work', spec.field_code, spec.field_name, spec.data_type, spec.required,
                    CASE spec.field_code
                        WHEN 'permit_kind_marks' THEN '不需要许可就留空。需要时填动火、受限空间、吊装，多种用逗号分隔'
                        ELSE spec.field_name
                    END,
                    spec.sort_order, 1, 'V354', 'V354', rec.tenant_id, v_field,
                    false, spec.field_code = 'permit_kind_marks', false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT model.id, v_field, spec.required, spec.sort_order, 'V354', 'V354', false, rec.tenant_id,
                   'MODEL-standard-work', spec.field_code, true, true, true
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id AND model.code = 'MODEL-standard-work' AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category_type
            WHERE tenant_id = rec.tenant_id AND category_type_code = 'standard_work' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category_type (
                category_type_code, name, description, status, tenant_id, creator, updater, deleted,
                category_mode, entity_association_mode
            ) VALUES (
                'standard_work', '标准作业', '数据类型「标准作业」默认分类',
                1, rec.tenant_id, 'V354', 'V354', false, 'SIMPLE', 'MULTI'
            );
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'standard_work_root' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                NULL, '标准作业', 'standard_work_root', 'standard_work', 1, 1, 1, '标准作业',
                'V354', 'V354', false, rec.tenant_id, NULL
            );
        END IF;

        INSERT INTO dynamicbusiness.dynamic_model_category_relation (
            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
            model_code, category_code)
        SELECT model.id, category.id, 'standard_work', 1, 'V354', 'V354', false, rec.tenant_id,
               'MODEL-standard-work', 'standard_work_root'
        FROM dynamicbusiness.dynamic_model model
        JOIN dynamicbusiness.dynamic_category category
          ON category.tenant_id = rec.tenant_id AND category.code = 'standard_work_root' AND category.deleted = false
        WHERE model.tenant_id = rec.tenant_id AND model.code = 'MODEL-standard-work' AND model.deleted = false
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
              WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                AND own.model_code = 'MODEL-standard-work' AND own.category_code = 'standard_work_root'
          );
        EXECUTE format($c$
            INSERT INTO dynamicbusiness.%I (
                model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                model_code, category_code)
            SELECT model.id, category.id, 'standard_work', 1, 'V354', 'V354', false, %s,
                   'MODEL-standard-work', 'standard_work_root'
            FROM dynamicbusiness.dynamic_model model
            JOIN dynamicbusiness.dynamic_category category
              ON category.tenant_id = %s AND category.code = 'standard_work_root' AND category.deleted = false
            WHERE model.tenant_id = %s AND model.code = 'MODEL-standard-work' AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.tenant_id = %s AND own.deleted = false
                    AND own.model_code = 'MODEL-standard-work' AND own.category_code = 'standard_work_root'
              )
        $c$, 'dynamic_model_category_relation_t' || rec.tenant_id::text,
             rec.tenant_id::text, rec.tenant_id::text, rec.tenant_id::text,
             'dynamic_model_category_relation_t' || rec.tenant_id::text, rec.tenant_id::text);

        SELECT data_layout_id, model_layout_id INTO v_src_data, v_src_model
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'work_permit' AND deleted = false
        ORDER BY id LIMIT 1;

        IF v_src_data IS NOT NULL AND EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'standard_work' AND deleted = false
              AND data_layout_id IS NULL
        ) THEN
            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '数据页签·standard_work', false, source_template_id, 'V354', 'V354', false, rec.tenant_id, settings_json
            FROM dynamicbusiness.dm_workbench_layout WHERE id = v_src_data
            RETURNING id INTO v_data;

            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '模型管理·standard_work', false, source_template_id, 'V354', 'V354', false, rec.tenant_id, settings_json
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
                           replace(replace(props::text, 'work_permit', 'standard_work'), '作业许可', '标准作业')::jsonb,
                           props_override, name, status, sort, description,
                           'V354', 'V354', false, rec.tenant_id
                    FROM platformresource.pr_component_props
                    WHERE id = v_row.props_id
                    RETURNING id INTO v_props;
                END IF;
                INSERT INTO dynamicbusiness.dm_data_tab_layout (
                    tenant_id, entity_type_code, column_kind, tab_id, props_id, enabled,
                    column_meta, creator, updater, deleted, layout_id)
                VALUES (
                    rec.tenant_id, 'standard_work', v_row.column_kind, v_row.tab_id, v_props, v_row.enabled,
                    replace(replace(v_row.column_meta::text, 'work_permit', 'standard_work'), '作业许可', '标准作业')::jsonb,
                    'V354', 'V354', false,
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
                    'standard_work', v_rel.edge_id, v_rel.from_column_identity, v_rel.to_column_identity,
                    v_rel.relation_kind,
                    replace(v_rel.from_type_code, 'work_permit', 'standard_work'),
                    replace(v_rel.to_type_code, 'work_permit', 'standard_work'),
                    v_rel.relation_meta, 'V354', 'V354', false, rec.tenant_id,
                    CASE WHEN v_rel.layout_id = v_src_data THEN v_data ELSE v_model_layout END);
            END LOOP;

            UPDATE dynamicbusiness.dynamic_entity_type
            SET data_layout_id = v_data, model_layout_id = v_model_layout,
                updater = 'V354', update_time = CURRENT_TIMESTAMP
            WHERE tenant_id = rec.tenant_id AND code = 'standard_work' AND deleted = false;
        END IF;

        PERFORM dynamicbusiness.v354_field(rec.tenant_id, 'standard_work_ids', '选用的标准作业', 'JSON', NULL, NULL);
        PERFORM dynamicbusiness.v354_field(rec.tenant_id, 'required_permit_kinds', '要办的许可种类', 'JSON', NULL, NULL);
        PERFORM dynamicbusiness.v354_field(rec.tenant_id, 'permit_kind', '许可种类', 'ENUM', NULL, kind_options);
        PERFORM dynamicbusiness.v354_field(rec.tenant_id, 'permit_holders', '具备证书的人员', 'JSON', NULL, NULL);
        PERFORM dynamicbusiness.v354_field(
            rec.tenant_id, 'work_permit_id', '作业许可', 'ENTITY_REF', 'dynamic-entity:work_permit', NULL);

        v_table := 'ent_repair_scheme_t' || rec.tenant_id::text;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS standard_work_ids jsonb', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS required_permit_kinds jsonb', v_table);
        v_table := 'ent_work_permit_t' || rec.tenant_id::text;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS permit_kind varchar(100)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS permit_holders jsonb', v_table);
        v_table := 'ent_repair_field_record_t' || rec.tenant_id::text;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS work_permit_id bigint', v_table);

        FOR spec IN
            SELECT * FROM (VALUES
                ('repair_scheme', 'standard_work_ids', '选用的标准作业', 'JSON', false, 20),
                ('repair_scheme', 'required_permit_kinds', '要办的许可种类', 'JSON', false, 21),
                ('work_permit', 'permit_kind', '许可种类', 'ENUM', true, 20),
                ('work_permit', 'permit_holders', '具备证书的人员', 'JSON', false, 21),
                ('repair_field_record', 'work_permit_id', '作业许可', 'REF', true, 20)
            ) AS t(catalog, field_code, field_name, data_type, required, sort_order)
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
                WHERE tenant_id = rec.tenant_id AND entity_type_code = spec.catalog
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    spec.catalog, spec.field_code, spec.field_name, spec.data_type, spec.required,
                    spec.field_name, spec.sort_order, 1, 'V354', 'V354', rec.tenant_id, v_field,
                    false, true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT model.id, v_field, spec.required, spec.sort_order, 'V354', 'V354', false, rec.tenant_id,
                   model.code, spec.field_code, true, true, true
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id AND model.entity_type_code = spec.catalog AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;

        UPDATE dynamicbusiness.dynamic_entity_type_base_field
        SET required = false, updater = 'V354', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND deleted = false
          AND entity_type_code = 'repair_field_record' AND field_code = 'response_id';
    END LOOP;
END $$;

INSERT INTO dynamicbusiness.dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT def.entity_type_code, def.operation_code, def.operation_name, def.state_field, def.from_states, def.to_state,
       '[]'::jsonb, '[]'::jsonb, def.criteria, def.effects, def.operation_name, def.page_codes, def.page_action, def.sort_no,
       'V354', 'V354', et.tenant_id
FROM (
    VALUES
        ('standard_work', 'create', '新建', '', '', '',
         '[]'::jsonb, '[]'::jsonb, '', '', 0),
        ('standard_work', 'update', '修改', '', '', '',
         '[]'::jsonb, '[]'::jsonb, '', '', 1),
        ('repair_scheme', 'submit', '提交审批', 'scheme_status', '草稿,已驳回', '待审批',
         '[{"rule":"required","field":"standard_work_ids","message":"请先选用标准作业"},
           {"rule":"required","field":"scheme_overview","message":"请填写事故概况"},
           {"rule":"required","field":"scheme_risk","message":"请填写风险评估"},
           {"rule":"required","field":"scheme_resources","message":"请填写资源需求"},
           {"rule":"required","field":"scheme_safety","message":"请填写安全措施"}]'::jsonb,
         '[]'::jsonb, 'work-repair-scheme', 'maintain', 2),
        ('repair_scheme', 'reject', '驳回', 'scheme_status', '待审批', '已驳回',
         '[]'::jsonb, '[]'::jsonb, 'work-repair-scheme', 'maintain', 3),
        ('repair_scheme', 'approve', '通过方案', 'scheme_status', '待审批', '已批准',
         '[]'::jsonb, '[]'::jsonb, 'work-repair-scheme', 'maintain', 4),
        ('repair_scheme', 'approve_rush', '一次性通过方案和许可', 'scheme_status', '草稿,已驳回', '已批准',
         '[{"rule":"required","field":"standard_work_ids","message":"请先选用标准作业"},
           {"rule":"required","field":"scheme_overview","message":"请填写事故概况"},
           {"rule":"required","field":"scheme_risk","message":"请填写风险评估"},
           {"rule":"required","field":"scheme_resources","message":"请填写资源需求"},
           {"rule":"required","field":"scheme_safety","message":"请填写安全措施"}]'::jsonb,
         '[{"rule":"approve_marked_permits"}]'::jsonb, 'work-repair-scheme', 'maintain', 5),
        ('work_permit', 'approve_with_scheme', '随方案通过', 'permit_status', '草稿', '已许可',
         '[{"rule":"qualified_permit_holders"}]'::jsonb, '[]'::jsonb, '', '', 9)
) AS def(entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
         criteria, effects, page_codes, page_action, sort_no)
JOIN (
    SELECT DISTINCT tenant_id, code FROM dynamicbusiness.dynamic_entity_type WHERE deleted = false
) et ON et.code = def.entity_type_code
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_operation own
    WHERE own.deleted = false AND own.tenant_id = et.tenant_id
      AND own.entity_type_code = def.entity_type_code AND own.operation_code = def.operation_code
);

UPDATE dynamicbusiness.tenant_capability_pack
SET opened_page_codes = CASE
        WHEN opened_page_codes IS NULL OR btrim(opened_page_codes) = '' THEN 'work-standard-work,work-repair-scheme'
        ELSE opened_page_codes
             || CASE WHEN opened_page_codes NOT LIKE '%work-standard-work%' THEN ',work-standard-work' ELSE '' END
             || CASE WHEN opened_page_codes NOT LIKE '%work-repair-scheme%' THEN ',work-repair-scheme' ELSE '' END
    END,
    updater = 'V354',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND pack_code = 'work-management'
  AND (opened_page_codes IS NULL OR opened_page_codes NOT LIKE '%work-standard-work%'
       OR opened_page_codes NOT LIKE '%work-repair-scheme%');

INSERT INTO dynamicbusiness.dynamic_page_role_grant (
    role_id, page_code, action, tenant_id, creator, updater, deleted
)
SELECT r.id, p.page_code, p.action, r.tenant_id, 'V354', 'V354', false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'work-management' AND pack.deleted = false
CROSS JOIN (
    VALUES
        ('work-standard-work', 'view'),
        ('work-standard-work', 'maintain'),
        ('work-repair-scheme', 'view'),
        ('work-repair-scheme', 'maintain')
) AS p(page_code, action)
WHERE r.deleted = false AND r.code = 'tenant_admin'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_page_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.page_code = p.page_code AND own.action = p.action AND own.deleted = false
  );

INSERT INTO dynamicbusiness.dynamic_catalog_role_grant (
    role_id, registry_code, operation, creator, updater, tenant_id, subject, deleted
)
SELECT r.id, 'standard_work', op.operation, 'V354', 'V354', r.tenant_id, sub.subject, false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'work-management' AND pack.deleted = false
CROSS JOIN (VALUES ('category'), ('model'), ('entity'), ('detail')) AS sub(subject)
CROSS JOIN (VALUES ('query'), ('create'), ('update'), ('delete')) AS op(operation)
WHERE r.deleted = false AND r.code = 'tenant_admin'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type e
      WHERE e.tenant_id = r.tenant_id AND e.code = 'standard_work' AND e.deleted = false
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_catalog_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.registry_code = 'standard_work' AND own.subject = sub.subject
        AND own.operation = op.operation AND own.deleted = false
  );

INSERT INTO dynamicbusiness.tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT parent.tenant_id, parent.id, item.title, item.page_code, item.sort,
       'V354', 'V354', false
FROM dynamicbusiness.tenant_portal_menu parent
CROSS JOIN (
    VALUES
        ('标准作业', 'work-standard-work', 0),
        ('抢修方案', 'work-repair-scheme', 5)
) AS item(title, page_code, sort)
WHERE parent.deleted = false AND parent.parent_id IS NULL
  AND parent.page_code IS NULL AND parent.title = '作业管理'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_portal_menu own
      WHERE own.tenant_id = parent.tenant_id AND own.deleted = false
        AND own.page_code = item.page_code
  );

DROP FUNCTION dynamicbusiness.v354_field(bigint, text, text, text, text, text);
