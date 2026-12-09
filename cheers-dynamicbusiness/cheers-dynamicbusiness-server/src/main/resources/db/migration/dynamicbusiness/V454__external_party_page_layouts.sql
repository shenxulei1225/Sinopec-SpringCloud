-- 外部施工单位、单位资质、外部施工人员由迁移插入目录时没有走创建路径，数据页和模型页没有区域清单。
-- 从同一租户已经由创建路径写好的人员资质布局复制区域、栏和栏上的组件，只替换目录编码和名称。
-- 已经挂过布局的目录不再写。

CREATE OR REPLACE FUNCTION dynamicbusiness.v454_clone_layout(
    p_source_layout bigint,
    p_name text,
    p_tenant bigint,
    p_to_code text,
    p_to_name text
) RETURNS bigint
LANGUAGE plpgsql
AS $$
DECLARE
    v_layout bigint;
    v_row record;
    v_props bigint;
BEGIN
    INSERT INTO dynamicbusiness.dm_workbench_layout (
        name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json
    )
    SELECT p_name, false, source_template_id, 'V454', 'V454', false, p_tenant, settings_json
    FROM dynamicbusiness.dm_workbench_layout
    WHERE id = p_source_layout AND deleted = false
    RETURNING id INTO v_layout;

    IF v_layout IS NULL THEN
        RETURN NULL;
    END IF;

    FOR v_row IN
        SELECT * FROM dynamicbusiness.dm_data_tab_layout
        WHERE layout_id = p_source_layout AND tenant_id = p_tenant AND deleted = false
        ORDER BY id
    LOOP
        v_props := NULL;
        IF v_row.props_id IS NOT NULL THEN
            INSERT INTO platformresource.pr_component_props (
                is_template, component_id, component_code, data_source, template_id, schema_version,
                props, props_override, name, status, sort, description, creator, updater, deleted, tenant_id
            )
            SELECT
                false, component_id, component_code,
                replace(replace(coalesce(data_source, ''), 'person_certificate', p_to_code), '人员资质', p_to_name),
                id, schema_version, props, props_override,
                left(replace(replace(coalesce(name, ''), 'person_certificate', p_to_code), '人员资质', p_to_name), 100),
                status, sort, description, 'V454', 'V454', false, p_tenant
            FROM platformresource.pr_component_props
            WHERE id = v_row.props_id
            RETURNING id INTO v_props;
        END IF;

        INSERT INTO dynamicbusiness.dm_data_tab_layout (
            tenant_id, entity_type_code, column_kind, tab_id, props_id, enabled, column_meta,
            creator, updater, deleted, layout_id
        ) VALUES (
            p_tenant,
            p_to_code,
            v_row.column_kind,
            v_row.tab_id,
            v_props,
            v_row.enabled,
            replace(replace(v_row.column_meta::text, 'person_certificate', p_to_code), '人员资质', p_to_name)::jsonb,
            'V454',
            'V454',
            false,
            v_layout
        );
    END LOOP;

    INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
        entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
        from_type_code, to_type_code, relation_meta, creator, updater, tenant_id, layout_id, deleted
    )
    SELECT
        p_to_code,
        'edge-' || substr(md5(edge_id || v_layout::text), 1, 12),
        from_column_identity,
        to_column_identity,
        relation_kind,
        p_to_code,
        p_to_code,
        relation_meta,
        'V454',
        'V454',
        p_tenant,
        v_layout,
        false
    FROM dynamicbusiness.dm_data_tab_column_relation
    WHERE layout_id = p_source_layout AND tenant_id = p_tenant AND deleted = false;

    RETURN v_layout;
END;
$$;

DO $$
DECLARE
    v_tenant bigint;
    v_code text;
    v_name text;
    v_src_data bigint;
    v_src_model bigint;
    v_data bigint;
    v_model bigint;
    v_has_data bigint;
    v_has_model bigint;
BEGIN
    FOR v_tenant, v_code, v_name, v_has_data, v_has_model IN
        SELECT tenant_id, code, name, data_layout_id, model_layout_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false
          AND code IN ('external_contractor', 'unit_qualification', 'external_worker')
          AND (data_layout_id IS NULL OR model_layout_id IS NULL)
    LOOP
        SELECT data_layout_id, model_layout_id
        INTO v_src_data, v_src_model
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = v_tenant AND code = 'person_certificate' AND deleted = false;

        IF v_has_data IS NULL AND v_src_data IS NOT NULL THEN
            v_data := dynamicbusiness.v454_clone_layout(
                v_src_data, '数据页签·' || v_code, v_tenant, v_code, v_name);
        ELSE
            v_data := v_has_data;
        END IF;

        IF v_has_model IS NULL AND v_src_model IS NOT NULL THEN
            v_model := dynamicbusiness.v454_clone_layout(
                v_src_model, '模型管理·' || v_code, v_tenant, v_code, v_name);
        ELSE
            v_model := v_has_model;
        END IF;

        UPDATE dynamicbusiness.dynamic_entity_type
        SET data_layout_id = v_data,
            model_layout_id = v_model,
            updater = 'V454',
            update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = v_tenant AND code = v_code AND deleted = false;
    END LOOP;
END;
$$;

DROP FUNCTION dynamicbusiness.v454_clone_layout(bigint, text, bigint, text, text);
