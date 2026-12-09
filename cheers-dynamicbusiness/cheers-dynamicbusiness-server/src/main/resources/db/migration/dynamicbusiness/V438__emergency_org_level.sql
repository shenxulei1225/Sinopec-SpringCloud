-- 机构层级：应急自己的目录。一行是一个组织节点和它的级别。不改组织机构那条记录。
SET search_path TO dynamicbusiness;

DO $$
DECLARE
    rec record;
    v_table text;
    v_field_id bigint;
    spec record;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'emergentcy_plan'
    LOOP
        v_table := 'ent_emergency_org_level_t' || rec.tenant_id::text;
        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigserial PRIMARY KEY,
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'emergency_org_level',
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
                organization_id varchar(32),
                org_level varchar(32)
            )$c$, v_table, rec.tenant_id::text);
        EXECUTE format(
            'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (tenant_id, organization_id) WHERE deleted = false',
            'uk_' || v_table || '_org', v_table);

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'emergency_org_level' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'emergency_org_level', '机构层级',
                   '应急里每个组织节点是集团、公司还是所属单位',
                   '机构层级',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V438', 'V438', false, rec.tenant_id, '应急管理', 'NATIVE', 'MULTI';
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model
            WHERE tenant_id = rec.tenant_id AND code = 'MODEL-emergency-org-level' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_model (
                code, name, entity_type_code, description, status, sort,
                creator, updater, deleted, tenant_id, governance_status
            ) VALUES (
                'MODEL-emergency-org-level', '机构层级', 'emergency_org_level',
                '机构层级', 1, 0, 'V438', 'V438', false, rec.tenant_id, 'COMPANY'
            );
        END IF;

        FOR spec IN
            SELECT * FROM (VALUES
                ('organization_id', '组织节点', 1),
                ('org_level', '机构层级', 2)
            ) AS t(field_code, field_name, sort_order)
        LOOP
            SELECT id INTO v_field_id FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = spec.field_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_field_id IS NULL THEN
                INSERT INTO dynamicbusiness.dynamic_field (
                    code, name, type, description, source, status, creator, updater, deleted, tenant_id, governance_status
                ) VALUES (
                    spec.field_code, spec.field_name, 'STRING', spec.field_name, 'USER', 1,
                    'V438', 'V438', false, rec.tenant_id, 'COMPANY'
                ) RETURNING id INTO v_field_id;
            END IF;
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'emergency_org_level'
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'emergency_org_level', spec.field_code, spec.field_name, 'STRING', false,
                    spec.field_name, spec.sort_order, 1, 'V438', 'V438', rec.tenant_id, v_field_id,
                    false, true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT model.id, v_field_id, false, spec.sort_order, 'V438', 'V438', false, rec.tenant_id,
                   model.code, spec.field_code, true, true, true
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id
              AND model.code = 'MODEL-emergency-org-level'
              AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;
    END LOOP;
END $$;

UPDATE tenant_portal_menu
SET title = '应急指挥机构配置', updater = '1', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND page_code = 'emergency-command-roster' AND title = '应急指挥人员配置';
