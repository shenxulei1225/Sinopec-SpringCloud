-- 应急指挥人员配置改成：一个管理单元的一个部门，配分管领导、经理、副经理。
-- 预案格子统一用这三个职务，并记下部门名称。不按预案各存一套人。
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
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS department_name varchar(255)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS supervising_leader_id varchar(32)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS manager_id varchar(32)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS deputy_manager_id varchar(32)', v_table);
        EXECUTE format('DROP INDEX IF EXISTS dynamicbusiness.%I', 'uk_' || v_table || '_seat');
        EXECUTE format(
            'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (tenant_id, unit_registry, unit_id, department_name) WHERE deleted = false',
            'uk_' || v_table || '_department', v_table);

        UPDATE dynamicbusiness.dynamic_entity_type
        SET description = '每个管理单元给一个部门配置分管领导、经理和副经理',
            updater = 'V401', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND code = 'emergency_command_roster' AND deleted = false;

        UPDATE dynamicbusiness.dynamic_entity_type_base_field
        SET deleted = true, updater = 'V401', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND entity_type_code = 'emergency_command_roster' AND deleted = false
          AND field_code IN ('plan_id', 'group_name', 'role_name', 'post_name', 'duty_code', 'person_a_id', 'person_b_id');
        UPDATE dynamicbusiness.dynamic_model_field_assignment
        SET deleted = true, updater = 'V401', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND deleted = false
          AND model_code = 'MODEL-emergency-command-roster'
          AND field_code IN ('plan_id', 'group_name', 'role_name', 'post_name', 'duty_code', 'person_a_id', 'person_b_id');

        FOR spec IN
            SELECT * FROM (VALUES
                ('department_name', '部门', 3),
                ('supervising_leader_id', '分管领导', 4),
                ('manager_id', '经理', 5),
                ('deputy_manager_id', '副经理', 6)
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
                    'V401', 'V401', false, rec.tenant_id, 'COMPANY'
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
                    spec.field_name, spec.sort_order, 1, 'V401', 'V401', rec.tenant_id, v_field_id,
                    false, true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT model.id, v_field_id, false, spec.sort_order, 'V401', 'V401', false, rec.tenant_id,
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

-- 同一张指挥图里，部门名以部、中心或右括号结尾时，把职务收成三个词。
CREATE OR REPLACE FUNCTION dynamicbusiness.v401_unify_seat(seat jsonb, siblings jsonb)
RETURNS jsonb
LANGUAGE plpgsql
AS $$
DECLARE
    post text := COALESCE(seat->>'postName', '');
    prefix text;
    duty text;
    title text;
    sibling jsonb;
    paired boolean := false;
BEGIN
    IF post = '' OR post LIKE '%全体员工%' OR post LIKE '%有关人员%' THEN
        RETURN seat;
    END IF;
    IF seat->>'dutyCode' = 'pipeline-principal' THEN
        prefix := '管道工程部';
        duty := 'manager';
        title := '经理';
    ELSIF seat->>'dutyCode' = 'lng-principal' THEN
        prefix := 'LNG工程部';
        duty := 'manager';
        title := '经理';
    ELSIF post LIKE '%主管领导' THEN
        prefix := left(post, length(post) - length('主管领导'));
        duty := 'supervising';
        title := '分管领导';
    ELSIF post LIKE '%主要负责人' THEN
        prefix := left(post, length(post) - length('主要负责人'));
        duty := 'manager';
        title := '经理';
    ELSIF post LIKE '%副经理' THEN
        prefix := left(post, length(post) - length('副经理'));
        duty := 'deputy';
        title := '副经理';
    ELSIF post LIKE '%经理' THEN
        prefix := left(post, length(post) - length('经理'));
        duty := 'manager';
        title := '经理';
    ELSIF post LIKE '%负责人' THEN
        prefix := left(post, length(post) - length('负责人'));
        FOR sibling IN SELECT value FROM jsonb_array_elements(COALESCE(siblings, '[]'::jsonb))
        LOOP
            IF COALESCE(sibling->>'postName', '') = prefix || '主要负责人'
               OR (prefix = '管道工程部' AND sibling->>'dutyCode' = 'pipeline-principal')
               OR (prefix = 'LNG工程部' AND sibling->>'dutyCode' = 'lng-principal') THEN
                paired := true;
            END IF;
        END LOOP;
        IF paired THEN
            duty := 'deputy';
            title := '副经理';
        ELSE
            duty := 'manager';
            title := '经理';
        END IF;
    ELSE
        RETURN seat;
    END IF;
    IF prefix = '' OR NOT (prefix ~ '部$' OR prefix ~ '中心$' OR prefix ~ '）$') THEN
        RETURN seat;
    END IF;
    RETURN jsonb_set(
        jsonb_set(
            jsonb_set(seat, '{postName}', to_jsonb(prefix || title)),
            '{dutyCode}', to_jsonb(duty)),
        '{departmentName}', to_jsonb(prefix));
END;
$$;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{command_org_template,levels}',
        (
            SELECT jsonb_agg(replaced.level_json ORDER BY replaced.level_ord)
            FROM (
                SELECT
                    lvl.ord AS level_ord,
                    jsonb_set(lvl.level, '{groups}', (
                        SELECT jsonb_agg(
                            jsonb_set(g.grp, '{seats}', (
                                SELECT COALESCE(jsonb_agg(
                                    dynamicbusiness.v401_unify_seat(seat.seat, (
                                        SELECT jsonb_agg(other.seat)
                                        FROM jsonb_array_elements(lvl.level -> 'groups') og,
                                             jsonb_array_elements(COALESCE(og -> 'seats', '[]'::jsonb)) other(seat)
                                    ))
                                    ORDER BY seat.ord
                                ), '[]'::jsonb)
                                FROM jsonb_array_elements(COALESCE(g.grp -> 'seats', '[]'::jsonb))
                                    WITH ORDINALITY AS seat(seat, ord)
                            ))
                            ORDER BY g.ord
                        )
                        FROM jsonb_array_elements(lvl.level -> 'groups') WITH ORDINALITY AS g(grp, ord)
                    )) AS level_json
                FROM jsonb_array_elements(plan.custom_fields #> '{command_org_template,levels}')
                    WITH ORDINALITY AS lvl(level, ord)
            ) AS replaced
        )
    ),
    updater = 'V401',
    update_time = CURRENT_TIMESTAMP
WHERE plan.deleted = false
  AND plan.id IN (10, 11, 12, 13, 14, 15, 16);

DROP FUNCTION dynamicbusiness.v401_unify_seat(jsonb, jsonb);
