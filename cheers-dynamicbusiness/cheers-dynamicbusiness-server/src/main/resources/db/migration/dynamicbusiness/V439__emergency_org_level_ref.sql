-- 机构层级的组织节点沿用字段库里的引用字段。专用列改成编号，基础字段改成引用。
SET search_path TO dynamicbusiness;

DO $$
DECLARE
    rec record;
    v_table text;
    v_index text;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'emergency_org_level'
    LOOP
        v_table := 'ent_emergency_org_level_t' || rec.tenant_id::text;
        v_index := 'uk_' || v_table || '_org';
        EXECUTE format('DROP INDEX IF EXISTS dynamicbusiness.%I', v_index);
        EXECUTE format($c$
            ALTER TABLE dynamicbusiness.%I
                ALTER COLUMN organization_id TYPE bigint
                USING NULLIF(organization_id::text, '')::bigint
        $c$, v_table);
        EXECUTE format(
            'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (tenant_id, organization_id) WHERE deleted = false',
            v_index, v_table);
    END LOOP;
END $$;

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET data_type = 'REF', updater = 'V439', update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'emergency_org_level'
  AND field_code = 'organization_id'
  AND data_type <> 'REF';
