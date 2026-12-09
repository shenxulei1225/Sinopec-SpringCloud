-- 应急指挥人员配置改为记下 A 岗、B 岗所选的职务，不再记下人。
-- 人仍在职务任职里。旧的人员编号列留着，运行时不再读取。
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
        WHERE deleted = false AND code = 'emergency_command_roster'
    LOOP
        v_table := 'ent_emergency_command_roster_t' || rec.tenant_id::text;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS department_id varchar(32)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS post_a_id varchar(32)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS post_b_id varchar(32)', v_table);

        UPDATE dynamicbusiness.dynamic_entity_type
        SET description = '每个管理单元按每份预案给一个部门的 A 岗和 B 岗各选一个职务',
            updater = 'V441', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND code = 'emergency_command_roster' AND deleted = false;

        FOR spec IN
            SELECT * FROM (VALUES
                ('department_id', '部门', 7),
                ('post_a_id', 'A岗职务', 8),
                ('post_b_id', 'B岗职务', 9)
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
                    'V441', 'V441', false, rec.tenant_id, 'COMPANY'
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
                    spec.field_name, spec.sort_order, 1, 'V441', 'V441', rec.tenant_id, v_field_id,
                    false, true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT model.id, v_field_id, false, spec.sort_order, 'V441', 'V441', false, rec.tenant_id,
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
