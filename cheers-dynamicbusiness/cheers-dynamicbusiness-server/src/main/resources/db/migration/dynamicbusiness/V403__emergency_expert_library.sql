-- 应急专家库：按公司（集团、省公司）和预案各记一份名单。
-- 现有能读出的名单只有网络及信息系统安全预案附件。集团和每家省公司先用同一批人，人名允许重复。
-- 公共卫生预案的专家库附件没有读出人名，不编造。分公司、作业区、场站不建这本库。
-- 打开页面不补人。

CREATE OR REPLACE FUNCTION dynamicbusiness.v403_clone_layout(
    p_source_layout bigint,
    p_name text,
    p_tenant bigint,
    p_from_code text,
    p_to_code text,
    p_from_name text,
    p_to_name text
) RETURNS bigint
LANGUAGE plpgsql
AS $$
DECLARE
    v_layout bigint;
    v_row record;
    v_props bigint;
    v_tab_id bigint;
BEGIN
    CREATE TEMP TABLE v403_layout ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dm_workbench_layout WHERE id = p_source_layout;
    UPDATE v403_layout SET
        id = nextval('dynamicbusiness.dm_workbench_layout_id_seq'),
        name = p_name,
        is_template = false,
        tenant_id = p_tenant,
        creator = 'V403',
        create_time = CURRENT_TIMESTAMP,
        updater = 'V403',
        update_time = CURRENT_TIMESTAMP,
        deleted = false;
    INSERT INTO dynamicbusiness.dm_workbench_layout SELECT * FROM v403_layout;
    SELECT id INTO v_layout FROM v403_layout;

    CREATE TEMP TABLE v403_tabs ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dm_data_tab_layout
        WHERE layout_id = p_source_layout AND deleted = false;
    CREATE TEMP TABLE v403_tab_ids ON COMMIT DROP AS
        SELECT id AS old_id FROM v403_tabs;

    PERFORM pg_advisory_xact_lock(40301);
    SELECT COALESCE(MAX(id), 0) INTO v_tab_id FROM dynamicbusiness.dm_data_tab_layout;

    FOR v_row IN SELECT old_id FROM v403_tab_ids LOOP
        v_props := NULL;
        IF (SELECT props_id FROM v403_tabs WHERE id = v_row.old_id) IS NOT NULL THEN
            CREATE TEMP TABLE v403_props ON COMMIT DROP AS
                SELECT * FROM platformresource.pr_component_props
                WHERE id = (SELECT props_id FROM v403_tabs WHERE id = v_row.old_id);
            UPDATE v403_props SET
                id = nextval('platformresource.pr_component_props_id_seq'),
                name = replace(replace(coalesce(name, ''), p_from_name, p_to_name), p_from_code, p_to_code),
                props = replace(replace(coalesce(props, ''), p_from_name, p_to_name), p_from_code, p_to_code),
                data_source = replace(replace(coalesce(data_source, ''), p_from_name, p_to_name), p_from_code, p_to_code),
                tenant_id = p_tenant,
                creator = 'V403',
                create_time = CURRENT_TIMESTAMP,
                updater = 'V403',
                update_time = CURRENT_TIMESTAMP,
                deleted = false;
            INSERT INTO platformresource.pr_component_props SELECT * FROM v403_props;
            SELECT id INTO v_props FROM v403_props;
            DROP TABLE v403_props;
        END IF;

        v_tab_id := v_tab_id + 1;
        UPDATE v403_tabs SET
            id = v_tab_id,
            layout_id = v_layout,
            entity_type_code = p_to_code,
            props_id = v_props,
            tenant_id = p_tenant,
            column_meta = replace(replace(coalesce(column_meta::text, '{}'), p_from_code, p_to_code), p_from_name, p_to_name)::jsonb,
            creator = 'V403',
            create_time = CURRENT_TIMESTAMP,
            updater = 'V403',
            update_time = CURRENT_TIMESTAMP,
            deleted = false
        WHERE id = v_row.old_id;
    END LOOP;
    DROP TABLE v403_tab_ids;
    INSERT INTO dynamicbusiness.dm_data_tab_layout SELECT * FROM v403_tabs;

    INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
        entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
        from_type_code, to_type_code, relation_meta, creator, tenant_id, layout_id, deleted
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
        'V403',
        p_tenant,
        v_layout,
        false
    FROM dynamicbusiness.dm_data_tab_column_relation
    WHERE layout_id = p_source_layout AND deleted = false AND tenant_id = p_tenant;

    UPDATE platformresource.pr_component_props
    SET props = replace(
            props,
            '"displayContent":["name"]',
            '"displayContent":["name","organization_id","expert_post","expert_title","employer_name","mobile"]')
    WHERE id IN (SELECT props_id FROM v403_tabs WHERE column_kind = 'ENTITY' AND props_id IS NOT NULL);

    DROP TABLE v403_tabs;
    DROP TABLE v403_layout;
    RETURN v_layout;
END;
$$;

DO $$
DECLARE
    rec record;
    v_table text;
    v_org_table text;
    v_plan_table text;
    v_data bigint;
    v_model_layout bigint;
    v_field_id bigint;
    v_model_id bigint;
    v_root bigint;
    v_plan_cat bigint;
    v_plan_id bigint;
    spec record;
BEGIN
    CREATE TEMP TABLE v403_experts (
        sort_no integer,
        expert_post text,
        person_name text,
        expert_title text,
        employer_name text,
        mobile text
    ) ON COMMIT DROP;
    INSERT INTO v403_experts (sort_no, expert_post, person_name, expert_title, employer_name, mobile) VALUES
        (1, '安全专家', '宋涛', '高级专家', '嘉诚瑞杰', '17812215760'),
        (2, '安全专家', '孙忠伟', '高级专家', '昆仑数智', '13911982472'),
        (3, '安全专家', '刘学忠', '处长', '中国交通建设集团信息部安全处', '18910569919'),
        (4, '安全专家', '张增波', '安全经理', '公安部一所信息安全部安全监测负责人', '15600692369'),
        (5, '安全专家', '查振学', '高级经理', '国家电投集团中国电力科信部', '18910290172'),
        (6, '安全专家', '杨扬', '高级主管', '中国电力建设集团（股份）有限公司信息化管理部', '18600062670'),
        (7, '安全专家', '牛月坤', '总监', '国家能源集团神华信息技术有限公司网络安全与信息安全中心', '18710251115'),
        (8, '安全专家', '罗建东', '处长', '中国华电集团科技信息部网络安全与技术处', '18601086677'),
        (9, '安全专家', '张萌', '副总经理', '国家电投集团数字科技有限公司网络安全部', '18611069367'),
        (10, '安全专家', '金涛', '副总经理', '中国中车信息技术公司基础及安全部', '18601073553'),
        (11, '安全专家', '魏骞', '部门经理', '中粮集团信科云管中心网络安全部', '13810285925'),
        (12, '安全专家', '郑显民', '高级网络安全工程师', '国家能源集团信息技术有限公司', '18910395792'),
        (13, '通信专家', '瞿洁武', '高级主管', '石化盈科', '13718768789'),
        (14, '云平台专家', '陈磊', '高级主管', '中国电子', '18516891519');

    FOR rec IN
        SELECT tenant_id, data_layout_id, model_layout_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'emergency_team'
          AND data_layout_id IS NOT NULL AND model_layout_id IS NOT NULL
    LOOP
        v_table := 'ent_emergency_expert_t' || rec.tenant_id::text;
        v_org_table := 'ent_organization_t' || rec.tenant_id::text;
        v_plan_table := 'ent_emergentcy_plan_t' || rec.tenant_id::text;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'emergency_expert' AND deleted = false
        ) THEN
            v_data := dynamicbusiness.v403_clone_layout(
                rec.data_layout_id, '数据页签·emergency_expert', rec.tenant_id,
                'emergency_team', 'emergency_expert', '应急队伍', '应急专家库');
            v_model_layout := dynamicbusiness.v403_clone_layout(
                rec.model_layout_id, '模型管理·emergency_expert', rec.tenant_id,
                'emergency_team', 'emergency_expert', '应急队伍', '应急专家库');

            EXECUTE format($c$
                CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                    id bigserial PRIMARY KEY,
                    tenant_id bigint NOT NULL DEFAULT %s,
                    entity_type_code varchar(64) NOT NULL DEFAULT 'emergency_expert',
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
                    organization_id bigint,
                    expert_plan_id bigint,
                    expert_post varchar(64),
                    expert_title varchar(128),
                    employer_name varchar(255),
                    mobile varchar(32)
                )$c$, v_table, rec.tenant_id::text);
            EXECUTE format(
                'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (code, tenant_id) WHERE deleted = false AND code IS NOT NULL',
                'uk_' || v_table || '_code_tenant', v_table);
            EXECUTE format(
                'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (tenant_id, organization_id, expert_plan_id, mobile) WHERE deleted = false',
                'uk_' || v_table || '_seat', v_table);

            CREATE TEMP TABLE v403_type ON COMMIT DROP AS
                SELECT * FROM dynamicbusiness.dynamic_entity_type
                WHERE tenant_id = rec.tenant_id AND code = 'emergency_team' AND deleted = false;
            UPDATE v403_type SET
                id = nextval('dynamicbusiness.dynamic_entity_type_id_seq'),
                code = 'emergency_expert',
                name = '应急专家库',
                description = '按集团或省公司、再按预案记的专家名单。一条记录是这个公司这份预案下的一位专家。',
                alias = '应急专家库',
                dedicated_table_name = v_table,
                data_layout_id = v_data,
                model_layout_id = v_model_layout,
                association_fields = '{}'::jsonb,
                sort = COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                                 WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                creator = 'V403',
                create_time = CURRENT_TIMESTAMP,
                updater = 'V403',
                update_time = CURRENT_TIMESTAMP,
                deleted = false,
                tenant_id = rec.tenant_id,
                group_name = '应急管理';
            INSERT INTO dynamicbusiness.dynamic_entity_type SELECT * FROM v403_type;
            DROP TABLE v403_type;

            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model
                WHERE tenant_id = rec.tenant_id AND code = 'MODEL-emergency-expert' AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_model (
                    code, name, entity_type_code, description, status, sort,
                    creator, updater, deleted, tenant_id, governance_status
                ) VALUES (
                    'MODEL-emergency-expert', '应急专家', 'emergency_expert',
                    '一位应急专家', 1, 0, 'V403', 'V403', false, rec.tenant_id, 'COMPANY'
                );
            END IF;

            FOR spec IN
                SELECT * FROM (VALUES
                    ('organization_id', '所属公司', 'REF', 1),
                    ('expert_plan_id', '所属预案', 'REF', 2),
                    ('expert_post', '岗位', 'TEXT', 3),
                    ('expert_title', '职务', 'TEXT', 4),
                    ('employer_name', '所在单位', 'TEXT', 5),
                    ('mobile', '手机', 'TEXT', 6)
                ) AS t(field_code, field_name, data_type, sort_order)
            LOOP
                SELECT id INTO v_field_id FROM dynamicbusiness.dynamic_field
                WHERE tenant_id = rec.tenant_id AND code = spec.field_code AND deleted = false
                ORDER BY id LIMIT 1;
                IF v_field_id IS NULL THEN
                    INSERT INTO dynamicbusiness.dynamic_field (
                        code, name, type, description, source, status, creator, updater, deleted, tenant_id, governance_status
                    ) VALUES (
                        spec.field_code, spec.field_name,
                        CASE WHEN spec.data_type = 'REF' THEN 'ENTITY_REF' ELSE 'TEXT' END,
                        spec.field_name, 'USER', 1,
                        'V403', 'V403', false, rec.tenant_id, 'COMPANY'
                    ) RETURNING id INTO v_field_id;
                END IF;
                IF NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                    WHERE tenant_id = rec.tenant_id AND entity_type_code = 'emergency_expert'
                      AND field_code = spec.field_code AND deleted = false
                ) THEN
                    INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                        entity_type_code, field_code, field_name, data_type, required, description,
                        sort_order, status, creator, updater, tenant_id, library_field_id,
                        is_searchable, is_filterable, is_sortable
                    ) VALUES (
                        'emergency_expert', spec.field_code, spec.field_name, spec.data_type,
                        spec.field_code IN ('organization_id', 'expert_plan_id'),
                        spec.field_name, spec.sort_order, 1, 'V403', 'V403', rec.tenant_id, v_field_id,
                        spec.field_code = 'mobile', true, false
                    );
                END IF;
                INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                    model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                    model_code, field_code, create_visible, edit_visible, detail_visible, target_entity_type
                )
                SELECT model.id, v_field_id,
                       spec.field_code IN ('organization_id', 'expert_plan_id'),
                       spec.sort_order, 'V403', 'V403', false, rec.tenant_id,
                       model.code, spec.field_code, true, true, true,
                       CASE spec.field_code
                           WHEN 'organization_id' THEN 'organization'
                           WHEN 'expert_plan_id' THEN 'emergentcy_plan'
                           ELSE NULL
                       END
                FROM dynamicbusiness.dynamic_model model
                WHERE model.tenant_id = rec.tenant_id
                  AND model.code = 'MODEL-emergency-expert'
                  AND model.deleted = false
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                      WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                        AND own.field_code = spec.field_code AND own.deleted = false
                  );
            END LOOP;

            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_catalog_ownership
                WHERE tenant_id = rec.tenant_id AND deleted = false
                  AND registry_code = 'emergency_expert' AND field_code = 'organization_id'
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_catalog_ownership (
                    registry_code, field_code, target_registry_code, required, multi_valued,
                    creator, updater, tenant_id
                ) VALUES (
                    'emergency_expert', 'organization_id', 'organization', true, false,
                    'V403', 'V403', rec.tenant_id
                );
            END IF;

            INSERT INTO dynamicbusiness.dynamic_catalog_role_grant (
                role_id, registry_code, subject, operation, tenant_id,
                creator, create_time, updater, update_time, deleted
            )
            SELECT g.role_id, 'emergency_expert', g.subject, g.operation, rec.tenant_id,
                   'V403', CURRENT_TIMESTAMP, 'V403', CURRENT_TIMESTAMP, false
            FROM dynamicbusiness.dynamic_catalog_role_grant g
            WHERE g.tenant_id = rec.tenant_id AND g.deleted = false AND g.registry_code = 'emergency_team'
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_catalog_role_grant x
                  WHERE x.tenant_id = rec.tenant_id AND x.deleted = false
                    AND x.role_id = g.role_id AND x.registry_code = 'emergency_expert'
                    AND x.subject = g.subject AND x.operation = g.operation
              );

            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_category_type
                WHERE tenant_id = rec.tenant_id AND deleted = false AND category_type_code = 'emergency_expert'
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_category (
                    name, code, category_type_code, status, level, creator, tenant_id
                ) VALUES (
                    '应急专家库', 'emergency_expert_root', 'emergency_expert', 1, 1, 'V403', rec.tenant_id
                ) RETURNING id INTO v_root;
                UPDATE dynamicbusiness.dynamic_category
                SET tree_path = '/' || v_root::text || '/'
                WHERE id = v_root;
                INSERT INTO dynamicbusiness.dynamic_category_type (
                    category_type_code, name, description, status, creator, tenant_id,
                    category_mode, top_level_category_id
                ) VALUES (
                    'emergency_expert', '应急专家库', '按预案分的专家库', 1, 'V403', rec.tenant_id,
                    'SIMPLE', v_root
                );
            END IF;
        END IF;

        EXECUTE format(
            'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND publish_status = ''PUBLISHED'' AND name = %L ORDER BY version_no DESC LIMIT 1',
            v_plan_table, '网络及信息系统安全突发事件专项应急预案')
        INTO v_plan_id;

        IF v_plan_id IS NULL THEN
            CONTINUE;
        END IF;

        SELECT id INTO v_root FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND deleted = false AND code = 'emergency_expert_root';
        SELECT id INTO v_plan_cat FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND deleted = false AND code = 'expert-plan-network';
        IF v_plan_cat IS NULL AND v_root IS NOT NULL THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                name, code, category_type_code, parent_id, status, level, creator, tenant_id, parent_code
            ) VALUES (
                '网络及信息系统安全突发事件专家库', 'expert-plan-network', 'emergency_expert',
                v_root, 1, 2, 'V403', rec.tenant_id, 'emergency_expert_root'
            ) RETURNING id INTO v_plan_cat;
            UPDATE dynamicbusiness.dynamic_category
            SET tree_path = '/' || v_root::text || '/' || v_plan_cat::text || '/'
            WHERE id = v_plan_cat;
        END IF;

        SELECT id INTO v_model_id FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND deleted = false AND code = 'MODEL-emergency-expert';

        IF v_plan_cat IS NOT NULL AND v_model_id IS NOT NULL THEN
            INSERT INTO dynamicbusiness.dynamic_model_category_relation_t1 (
                model_id, category_id, entity_type_code, sort, creator, updater, tenant_id, model_code, category_code
            )
            SELECT v_model_id, v_plan_cat, 'emergency_expert', 0, 'V403', 'V403', rec.tenant_id,
                   'MODEL-emergency-expert', 'expert-plan-network'
            WHERE rec.tenant_id = 1
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation_t1 x
                  WHERE x.tenant_id = rec.tenant_id AND x.deleted = false
                    AND x.model_code = 'MODEL-emergency-expert' AND x.category_code = 'expert-plan-network'
              );
        END IF;

        IF v_model_id IS NULL OR v_plan_cat IS NULL THEN
            CONTINUE;
        END IF;

        EXECUTE format($ins$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, parent_id, sort, status,
                custom_fields, creator, updater, deleted,
                organization_id, expert_plan_id, expert_post, expert_title, employer_name, mobile
            )
            SELECT %s, 'emergency_expert', %s, e.person_name,
                   'EX-' || o.id::text || '-' || %s::text || '-' || e.mobile,
                   0, e.sort_no, 1,
                   '{}'::jsonb, 'V403', 'V403', false,
                   o.id, %s, e.expert_post, e.expert_title, e.employer_name, e.mobile
            FROM dynamicbusiness.%I o
            JOIN dynamicbusiness.dynamic_model m ON m.id = o.model_id AND m.deleted = false
            CROSS JOIN v403_experts e
            WHERE o.deleted = false
              AND m.name IN ('集团', '省公司')
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = %s
                    AND own.organization_id = o.id AND own.expert_plan_id = %s AND own.mobile = e.mobile
              )
        $ins$, v_table, rec.tenant_id, v_model_id, v_plan_id, v_plan_id, v_org_table, v_table, rec.tenant_id, v_plan_id);

        IF rec.tenant_id = 1 THEN
            INSERT INTO dynamicbusiness.dynamic_entity_category_relation_t1 (
                entity_id, category_id, entity_type_code, sort, creator, updater, tenant_id
            )
            SELECT ent.id, v_plan_cat, 'emergency_expert', ent.sort, 'V403', 'V403', rec.tenant_id
            FROM dynamicbusiness.ent_emergency_expert_t1 ent
            WHERE ent.deleted = false AND ent.expert_plan_id = v_plan_id
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_entity_category_relation_t1 x
                  WHERE x.deleted = false AND x.tenant_id = rec.tenant_id
                    AND x.entity_type_code = 'emergency_expert'
                    AND x.entity_id = ent.id AND x.category_id = v_plan_cat
              );

            INSERT INTO dynamicbusiness.dynamic_model_entity_relation_t1 (
                model_id, model_entity_type_code, entity_id, entity_type_code, sort, creator, updater, tenant_id
            )
            SELECT v_model_id, 'emergency_expert', ent.id, 'emergency_expert', ent.sort, 'V403', 'V403', rec.tenant_id
            FROM dynamicbusiness.ent_emergency_expert_t1 ent
            WHERE ent.deleted = false AND ent.expert_plan_id = v_plan_id
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_entity_relation_t1 x
                  WHERE x.deleted = false AND x.tenant_id = rec.tenant_id
                    AND x.model_entity_type_code = 'emergency_expert'
                    AND x.model_id = v_model_id AND x.entity_id = ent.id
              );
        END IF;
    END LOOP;
END $$;

DROP FUNCTION dynamicbusiness.v403_clone_layout(bigint, text, bigint, text, text, text, text);
