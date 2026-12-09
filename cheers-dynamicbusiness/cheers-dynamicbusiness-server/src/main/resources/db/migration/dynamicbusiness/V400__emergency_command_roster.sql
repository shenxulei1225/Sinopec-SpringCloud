-- 应急指挥人员配置：单独一本目录。一行是某个管理单元、某一份预案、某一格的 A 和 B。
-- 不写进预案指挥图，也不写进职务管理。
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
        v_table := 'ent_emergency_command_roster_t' || rec.tenant_id::text;
        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigserial PRIMARY KEY,
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'emergency_command_roster',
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
                unit_registry varchar(32),
                unit_id varchar(32),
                plan_id varchar(32),
                group_name varchar(255),
                role_name varchar(64),
                post_name varchar(255),
                duty_code varchar(64),
                person_a_id varchar(32),
                person_b_id varchar(32)
            )$c$, v_table, rec.tenant_id::text);
        EXECUTE format(
            'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (tenant_id, unit_registry, unit_id, plan_id, group_name, post_name, duty_code) WHERE deleted = false',
            'uk_' || v_table || '_seat', v_table);

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'emergency_command_roster' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'emergency_command_roster', '应急指挥人员配置',
                   '每个管理单元给应急预案的每一格配置 A 角和 B 角',
                   '应急指挥人员配置',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V400', 'V400', false, rec.tenant_id, '应急管理', 'NATIVE', 'MULTI';
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model
            WHERE tenant_id = rec.tenant_id AND code = 'MODEL-emergency-command-roster' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_model (
                code, name, entity_type_code, description, status, sort,
                creator, updater, deleted, tenant_id, governance_status
            ) VALUES (
                'MODEL-emergency-command-roster', '应急指挥人员配置', 'emergency_command_roster',
                '应急指挥人员配置', 1, 0, 'V400', 'V400', false, rec.tenant_id, 'COMPANY'
            );
        END IF;

        FOR spec IN
            SELECT * FROM (VALUES
                ('unit_registry', '管理单元目录', 1),
                ('unit_id', '管理单元', 2),
                ('plan_id', '应急预案', 3),
                ('group_name', '部门或指挥组', 4),
                ('role_name', '席位', 5),
                ('post_name', '应急职务', 6),
                ('duty_code', '职务编号', 7),
                ('person_a_id', 'A角', 8),
                ('person_b_id', 'B角', 9)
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
                    'V400', 'V400', false, rec.tenant_id, 'COMPANY'
                ) RETURNING id INTO v_field_id;
            END IF;
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'emergency_command_roster'
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'emergency_command_roster', spec.field_code, spec.field_name, 'STRING', false,
                    spec.field_name, spec.sort_order, 1, 'V400', 'V400', rec.tenant_id, v_field_id,
                    false, true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT model.id, v_field_id, false, spec.sort_order, 'V400', 'V400', false, rec.tenant_id,
                   model.code, spec.field_code, true, true, true
            FROM dynamicbusiness.dynamic_model model
            WHERE model.tenant_id = rec.tenant_id
              AND model.code = 'MODEL-emergency-command-roster'
              AND model.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                    AND own.field_code = spec.field_code AND own.deleted = false
              );
        END LOOP;
    END LOOP;
END $$;

UPDATE tenant_capability_pack
SET opened_page_codes = opened_page_codes || ',emergency-command-roster',
    updater = '1',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND pack_code = 'emergency'
  AND opened_page_codes IS NOT NULL
  AND opened_page_codes <> ''
  AND position('emergency-command-roster' IN opened_page_codes) = 0;

INSERT INTO tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT p.tenant_id, p.id, '应急指挥人员配置', 'emergency-command-roster',
       COALESCE((SELECT MAX(c.sort) + 1 FROM tenant_portal_menu c
                 WHERE c.deleted = false AND c.parent_id = p.id), 0),
       '1', '1', false
FROM tenant_portal_menu p
WHERE p.deleted = false
  AND p.title = '应急'
  AND (p.page_code IS NULL OR p.page_code = '')
  AND NOT EXISTS (
      SELECT 1 FROM tenant_portal_menu x
      WHERE x.deleted = false AND x.tenant_id = p.tenant_id AND x.page_code = 'emergency-command-roster'
  );

INSERT INTO dynamic_page_role_grant (
    role_id, page_code, action, creator, updater, tenant_id
)
SELECT DISTINCT g.role_id, 'emergency-command-roster', g.action, '1', '1', g.tenant_id
FROM dynamic_page_role_grant g
WHERE g.deleted = false
  AND g.page_code = 'emergency-plan'
  AND g.action IN ('view', 'maintain')
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_page_role_grant x
      WHERE x.deleted = false AND x.role_id = g.role_id
        AND x.page_code = 'emergency-command-roster' AND x.action = g.action
        AND x.tenant_id = g.tenant_id
  );
