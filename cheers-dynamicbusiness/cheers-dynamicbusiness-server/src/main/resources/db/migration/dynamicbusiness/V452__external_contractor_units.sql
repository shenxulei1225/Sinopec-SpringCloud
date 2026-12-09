-- 外部施工单位单独成册。外部施工人员记下所属单位编号。
-- 证书仍在人员资质里。本脚本不另建证书表，也不在启动或打开页面时补单位。
SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v452_field(
    p_tenant bigint,
    p_code text,
    p_name text,
    p_type text,
    p_provider text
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
        SET name = p_name,
            type = p_type,
            description = p_name,
            provider_code = COALESCE(p_provider, provider_code),
            updater = 'V452',
            update_time = CURRENT_TIMESTAMP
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

    CREATE TEMP TABLE v452_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v452_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code,
        name = p_name,
        type = p_type,
        description = p_name,
        provider_code = p_provider,
        options = NULL,
        creator = 'V452',
        create_time = CURRENT_TIMESTAMP,
        updater = 'V452',
        update_time = CURRENT_TIMESTAMP,
        deleted = false,
        tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v452_field;
    SELECT id INTO v_id FROM v452_field;
    DROP TABLE v452_field;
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
    unit_model bigint;
    unit_name text;
    unit_id bigint;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'external_worker'
    LOOP
        IF to_regclass('dynamicbusiness.ent_external_worker_t' || rec.tenant_id::text) IS NULL THEN
            CONTINUE;
        END IF;

        SELECT group_name INTO v_group
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'external_worker' AND deleted = false
        ORDER BY id LIMIT 1;

        v_table := 'ent_external_contractor_t' || rec.tenant_id::text;
        EXECUTE format('CREATE SEQUENCE IF NOT EXISTS dynamicbusiness.%I', v_table || '_id_seq');
        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigint PRIMARY KEY DEFAULT nextval(%L),
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'external_contractor',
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
                unit_contact varchar(255),
                contact_phone varchar(255)
            )$c$, v_table, 'dynamicbusiness.' || v_table || '_id_seq', rec.tenant_id::text);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS unit_contact varchar(255)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS contact_phone varchar(255)', v_table);
        EXECUTE format(
            'ALTER TABLE dynamicbusiness.ent_external_worker_t%s ADD COLUMN IF NOT EXISTS contractor_unit_id bigint',
            rec.tenant_id::text
        );

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'external_contractor' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'external_contractor', '外部施工单位', '没有系统账号、到场站或管线上施工的单位',
                   '外部施工单位',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V452', 'V452', false, rec.tenant_id, v_group, 'NATIVE', 'MULTI';
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model
            WHERE tenant_id = rec.tenant_id AND code = 'MODEL-external-contractor' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_model (
                code, name, entity_type_code, description, status, sort,
                creator, updater, deleted, tenant_id, governance_status
            ) VALUES (
                'MODEL-external-contractor', '外部施工单位', 'external_contractor', '外部施工单位', 1, 0,
                'V452', 'V452', false, rec.tenant_id, 'COMPANY'
            );
        END IF;

        SELECT id INTO unit_model
        FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-external-contractor' AND deleted = false
        ORDER BY id LIMIT 1;

        PERFORM dynamicbusiness.v452_field(rec.tenant_id, 'unit_contact', '联系人', 'TEXT', NULL);
        PERFORM dynamicbusiness.v452_field(rec.tenant_id, 'contact_phone', '联系电话', 'TEXT', NULL);
        PERFORM dynamicbusiness.v452_field(
            rec.tenant_id, 'contractor_unit_id', '所属施工单位', 'ENTITY_REF', 'dynamic-entity:external_contractor'
        );

        FOR spec IN
            SELECT * FROM (VALUES
                ('unit_contact', '联系人', 'TEXT', false, 1),
                ('contact_phone', '联系电话', 'TEXT', false, 2)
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
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'external_contractor'
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'external_contractor', spec.field_code, spec.field_name, spec.data_type, spec.required,
                    spec.field_name, spec.sort_order, 1, 'V452', 'V452', rec.tenant_id, v_field,
                    false, false, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT unit_model, v_field, spec.required, spec.sort_order, 'V452', 'V452', false, rec.tenant_id,
                   'MODEL-external-contractor', spec.field_code, true, true, true
            WHERE unit_model IS NOT NULL
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = unit_model
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;

        SELECT id INTO v_field
        FROM dynamicbusiness.dynamic_field
        WHERE tenant_id = rec.tenant_id AND code = 'contractor_unit_id' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_field IS NOT NULL THEN
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'external_worker'
                  AND field_code = 'contractor_unit_id' AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'external_worker', 'contractor_unit_id', '所属施工单位', 'REF', true,
                    '所属施工单位', 20, 1, 'V452', 'V452', rec.tenant_id, v_field,
                    true, true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible, target_entity_type
            )
            SELECT model.id, v_field, true, 20, 'V452', 'V452', false, rec.tenant_id,
                   'MODEL-external-worker', 'contractor_unit_id', true, true, true, 'external_contractor'
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id AND model.code = 'MODEL-external-worker' AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = 'contractor_unit_id' AND own.deleted = false
              );
        END IF;

        UPDATE dynamicbusiness.dynamic_model_field_assignment
        SET create_visible = false, edit_visible = false, required = false,
            updater = 'V452', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND model_code = 'MODEL-external-worker'
          AND field_code = 'contractor_name' AND deleted = false;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category_type
            WHERE tenant_id = rec.tenant_id AND category_type_code = 'external_contractor' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category_type (
                category_type_code, name, description, status, tenant_id, creator, updater, deleted,
                category_mode, entity_association_mode
            ) VALUES (
                'external_contractor', '外部施工单位', '数据类型「外部施工单位」默认分类',
                1, rec.tenant_id, 'V452', 'V452', false, 'SIMPLE', 'MULTI'
            );
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = 'external_contractor_root' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code
            ) VALUES (
                NULL, '外部施工单位', 'external_contractor_root', 'external_contractor', 1, 1, 1,
                '外部施工单位', 'V452', 'V452', false, rec.tenant_id, NULL
            );
        END IF;

        UPDATE dynamicbusiness.dynamic_category
        SET tree_path = '/' || id::text || '/', updater = 'V452', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND code = 'external_contractor_root' AND deleted = false
          AND (tree_path IS NULL OR btrim(tree_path) = '');

        UPDATE dynamicbusiness.dynamic_category_type t
        SET top_level_category_id = c.id, updater = 'V452', update_time = CURRENT_TIMESTAMP
        FROM dynamicbusiness.dynamic_category c
        WHERE t.tenant_id = rec.tenant_id AND c.tenant_id = rec.tenant_id
          AND t.category_type_code = 'external_contractor' AND c.code = 'external_contractor_root'
          AND t.deleted = false AND c.deleted = false
          AND t.top_level_category_id IS NULL;

        -- 人员上已经写下的单位名称，一次性收成单位。之后只认单位编号。
        FOR unit_name IN
            EXECUTE format($q$
                SELECT DISTINCT btrim(contractor_name)
                FROM dynamicbusiness.ent_external_worker_t%s
                WHERE deleted = false
                  AND contractor_unit_id IS NULL
                  AND contractor_name IS NOT NULL
                  AND btrim(contractor_name) <> ''
            $q$, rec.tenant_id::text)
        LOOP
            EXECUTE format(
                'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND tenant_id = %s AND name = %L LIMIT 1',
                v_table, rec.tenant_id::text, unit_name
            ) INTO unit_id;
            IF unit_id IS NULL AND unit_model IS NOT NULL THEN
                EXECUTE format($q$
                    INSERT INTO dynamicbusiness.%I (
                        tenant_id, entity_type_code, model_id, name, status, creator, updater, deleted
                    ) VALUES (%s, 'external_contractor', %s, %L, 1, 'V452', 'V452', false)
                    RETURNING id
                $q$, v_table, rec.tenant_id::text, unit_model, unit_name) INTO unit_id;
            END IF;
            IF unit_id IS NOT NULL THEN
                EXECUTE format($q$
                    UPDATE dynamicbusiness.ent_external_worker_t%s
                    SET contractor_unit_id = %s, updater = 'V452', update_time = CURRENT_TIMESTAMP
                    WHERE deleted = false
                      AND contractor_unit_id IS NULL
                      AND btrim(contractor_name) = %L
                $q$, rec.tenant_id::text, unit_id, unit_name);
            END IF;
        END LOOP;
    END LOOP;
END $$;

INSERT INTO dynamicbusiness.dynamic_model_category_relation (
    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
    model_code, category_code
)
SELECT model.id, category.id, model.entity_type_code, category.sort,
       'V452', 'V452', false, model.tenant_id, model.code, category.code
FROM dynamicbusiness.dynamic_model model
JOIN dynamicbusiness.dynamic_category category
  ON category.tenant_id = model.tenant_id
 AND category.code = 'external_contractor_root'
 AND category.deleted = false
WHERE model.deleted = false
  AND model.code = 'MODEL-external-contractor'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
      WHERE own.tenant_id = model.tenant_id
        AND own.model_code = model.code
        AND own.category_code = category.code
        AND own.deleted = false
  );

UPDATE dynamicbusiness.tenant_capability_pack
SET opened_page_codes = CASE
        WHEN opened_page_codes IS NULL OR btrim(opened_page_codes) = '' THEN 'work-external-contractor'
        WHEN position('work-external-contractor' IN opened_page_codes) > 0 THEN opened_page_codes
        ELSE opened_page_codes || ',work-external-contractor'
    END,
    updater = 'V452',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND pack_code = 'work-management';

INSERT INTO dynamicbusiness.dynamic_page_role_grant (
    role_id, page_code, action, tenant_id, creator, updater, deleted
)
SELECT r.id, p.page_code, p.action, r.tenant_id, 'V452', 'V452', false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'work-management' AND pack.deleted = false
CROSS JOIN (
    VALUES ('work-external-contractor', 'view'), ('work-external-contractor', 'maintain')
) AS p(page_code, action)
WHERE r.deleted = false
  AND r.code = 'tenant_admin'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_page_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.page_code = p.page_code AND own.action = p.action AND own.deleted = false
  );

INSERT INTO dynamicbusiness.dynamic_catalog_role_grant (
    role_id, registry_code, operation, creator, updater, tenant_id, subject, deleted
)
SELECT r.id, 'external_contractor', op.operation, 'V452', 'V452', r.tenant_id, sub.subject, false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'work-management' AND pack.deleted = false
CROSS JOIN (VALUES ('category'), ('model'), ('entity'), ('detail')) AS sub(subject)
CROSS JOIN (VALUES ('query'), ('create'), ('update'), ('delete')) AS op(operation)
WHERE r.deleted = false
  AND r.code = 'tenant_admin'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type e
      WHERE e.tenant_id = r.tenant_id AND e.code = 'external_contractor' AND e.deleted = false
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_catalog_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.registry_code = 'external_contractor' AND own.subject = sub.subject
        AND own.operation = op.operation AND own.deleted = false
  );

INSERT INTO dynamicbusiness.tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT parent.tenant_id, parent.id, '外部施工单位', 'work-external-contractor', 0,
       'V452', 'V452', false
FROM dynamicbusiness.tenant_portal_menu parent
WHERE parent.deleted = false
  AND parent.parent_id IS NULL
  AND parent.page_code IS NULL
  AND parent.title = '作业管理'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_portal_menu own
      WHERE own.tenant_id = parent.tenant_id AND own.deleted = false
        AND own.page_code = 'work-external-contractor'
  );

DROP FUNCTION dynamicbusiness.v452_field(bigint, text, text, text, text);
