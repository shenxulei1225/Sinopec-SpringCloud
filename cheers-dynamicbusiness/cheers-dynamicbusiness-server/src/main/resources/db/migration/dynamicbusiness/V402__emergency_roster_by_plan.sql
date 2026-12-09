-- 应急指挥人员按「管理单元 + 预案 + 部门」存。同一部门在不同预案里可以是不同的人。
SET search_path TO dynamicbusiness;

DO $$
DECLARE
    rec record;
    v_table text;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'emergency_command_roster'
    LOOP
        v_table := 'ent_emergency_command_roster_t' || rec.tenant_id::text;
        EXECUTE format('DROP INDEX IF EXISTS dynamicbusiness.%I', 'uk_' || v_table || '_department');
        EXECUTE format(
            'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (tenant_id, unit_registry, unit_id, plan_id, department_name) WHERE deleted = false',
            'uk_' || v_table || '_plan_dept', v_table);

        UPDATE dynamicbusiness.dynamic_entity_type
        SET description = '每个管理单元按每份预案给一个部门配置分管领导、经理和副经理',
            updater = 'V402', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND code = 'emergency_command_roster' AND deleted = false;

        UPDATE dynamicbusiness.dynamic_entity_type_base_field
        SET deleted = false, updater = 'V402', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND entity_type_code = 'emergency_command_roster'
          AND field_code = 'plan_id' AND deleted = true;

        UPDATE dynamicbusiness.dynamic_model_field_assignment
        SET deleted = false, updater = 'V402', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND model_code = 'MODEL-emergency-command-roster'
          AND field_code = 'plan_id' AND deleted = true;
    END LOOP;
END $$;
