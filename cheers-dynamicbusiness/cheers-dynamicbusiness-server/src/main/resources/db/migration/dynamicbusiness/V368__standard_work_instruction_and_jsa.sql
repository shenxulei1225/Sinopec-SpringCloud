-- 标准作业库：大类用于浏览，具体作业由人维护。
-- 作业指导用步骤树引用动作。许可提交前必须写工作安全分析。
-- 不按管理单位复制这本库。

UPDATE dynamicbusiness.dynamic_entity_type
SET name = '标准作业库', alias = '标准作业库', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND code = 'standard_work';

UPDATE dynamicbusiness.tenant_portal_menu
SET title = '标准作业库', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND page_code = 'work-standard-work';

UPDATE platformresource.pr_component_props p
SET name = '标准作业库-standard_work',
    data_source = replace(p.data_source, '"entityTypeCode":"work_permit"', '"entityTypeCode":"standard_work"'),
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dm_data_tab_layout layout
WHERE layout.deleted = false
  AND layout.props_id = p.id
  AND layout.entity_type_code = 'standard_work'
  AND p.data_source LIKE '%"entityTypeCode":"work_permit"%';

INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
    entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
    from_type_code, to_type_code, relation_meta, creator, updater, deleted, tenant_id, layout_id
)
SELECT 'standard_work',
       'edge-standard-work-detail-' || layout.layout_id::text,
       'ENTITY:' || entity_col.tab_id,
       'DETAIL:' || detail_col.tab_id,
       'ENTITY_DETAIL',
       'standard_work',
       'standard_work',
       '{"edgeAction":"detail_follow","enabledInteractions":[]}'::jsonb,
       'V368', 'V368', false, layout.tenant_id, layout.layout_id
FROM dynamicbusiness.dm_data_tab_layout layout
JOIN dynamicbusiness.dm_data_tab_layout entity_col
  ON entity_col.layout_id = layout.layout_id AND entity_col.deleted = false AND entity_col.column_kind = 'ENTITY'
JOIN dynamicbusiness.dm_data_tab_layout detail_col
  ON detail_col.layout_id = layout.layout_id AND detail_col.deleted = false AND detail_col.column_kind = 'DETAIL'
WHERE layout.deleted = false
  AND layout.entity_type_code = 'standard_work'
  AND layout.column_kind = 'ENTITY'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dm_data_tab_column_relation own
      WHERE own.deleted = false AND own.layout_id = layout.layout_id
        AND own.relation_kind = 'ENTITY_DETAIL'
  );

DO $$
DECLARE
    rec record;
    v_root_id bigint;
    v_model_id bigint;
    v_field_id bigint;
    v_cat_id bigint;
    v_table text;
    link_table text;
    model_link_table text;
    spec record;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        SELECT id INTO v_root_id FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work_root' AND deleted = false
        ORDER BY id LIMIT 1;
        SELECT id INTO v_model_id FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-standard-work' AND deleted = false
        ORDER BY id LIMIT 1;

        UPDATE dynamicbusiness.dynamic_category
        SET deleted = true, update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work_folder' AND deleted = false;

        FOR spec IN
            SELECT * FROM (VALUES
                ('sw-cat-env', '环境检测', 1),
                ('sw-cat-run', '运行参数', 2),
                ('sw-cat-excavate', '开挖', 3),
                ('sw-cat-weld', '焊接', 4),
                ('sw-cat-weld-inspect', '焊缝检测', 5),
                ('sw-cat-stress', '应力检测', 6),
                ('sw-cat-lift', '吊装', 7),
                ('sw-cat-confined', '受限空间进入', 8),
                ('sw-cat-backfill', '回填恢复', 9),
                ('sw-cat-restart', '复产评估', 10),
                ('sw-cat-aftermath', '后期处置', 11)
            ) AS t(code, name, sort_no)
        LOOP
            IF v_root_id IS NULL THEN
                CONTINUE;
            END IF;
            SELECT id INTO v_cat_id FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND code = spec.code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_cat_id IS NULL THEN
                INSERT INTO dynamicbusiness.dynamic_category (
                    parent_id, name, code, category_type_code, level, sort, status, description,
                    creator, updater, deleted, tenant_id, parent_code, tree_path
                ) VALUES (
                    v_root_id, spec.name, spec.code, 'standard_work', 2, spec.sort_no, 1, spec.name,
                    'V368', 'V368', false, rec.tenant_id, 'standard_work_root', NULL
                ) RETURNING id INTO v_cat_id;
            END IF;
            UPDATE dynamicbusiness.dynamic_category
            SET tree_path = '/' || v_root_id::text || '/' || v_cat_id::text || '/',
                parent_id = v_root_id,
                level = 2,
                update_time = CURRENT_TIMESTAMP
            WHERE id = v_cat_id;
            IF v_model_id IS NOT NULL THEN
                INSERT INTO dynamicbusiness.dynamic_model_category_relation (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code
                )
                SELECT v_model_id, v_cat_id, 'standard_work', spec.sort_no, 'V368', 'V368', false, rec.tenant_id,
                       'MODEL-standard-work', spec.code
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
                    WHERE own.tenant_id = rec.tenant_id AND own.deleted = false
                      AND own.model_code = 'MODEL-standard-work' AND own.category_code = spec.code
                );
                model_link_table := 'dynamic_model_category_relation_t' || rec.tenant_id::text;
                IF to_regclass('dynamicbusiness.' || model_link_table) IS NOT NULL THEN
                    EXECUTE format($c$
                        INSERT INTO dynamicbusiness.%I (
                            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                            model_code, category_code)
                        SELECT %s, %s, 'standard_work', %s, 'V368', 'V368', false, %s,
                               'MODEL-standard-work', %L
                        WHERE NOT EXISTS (
                            SELECT 1 FROM dynamicbusiness.%I own
                            WHERE own.deleted = false AND own.model_code = 'MODEL-standard-work'
                              AND own.category_code = %L
                        )
                    $c$, model_link_table, v_model_id, v_cat_id, spec.sort_no, rec.tenant_id,
                         spec.code, model_link_table, spec.code);
                END IF;
            END IF;
        END LOOP;

        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NOT NULL THEN
            EXECUTE format('UPDATE dynamicbusiness.%I SET deleted = true, update_time = CURRENT_TIMESTAMP WHERE deleted = false', v_table);
        END IF;
        link_table := 'dynamic_category_entity_link_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || link_table) IS NOT NULL THEN
            EXECUTE format(
                'UPDATE dynamicbusiness.%I SET deleted = true, update_time = CURRENT_TIMESTAMP WHERE deleted = false AND entity_type_code = ''standard_work''',
                link_table);
        END IF;

        UPDATE dynamicbusiness.dynamic_entity_relation
        SET deleted = true, update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND deleted = false
          AND source_entity_type_code = 'standard_work';

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type_capability
            WHERE tenant_id = rec.tenant_id AND entity_type_code = 'standard_work'
              AND capability_code = 'step-structure' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type_capability (
                tenant_id, entity_type_code, capability_code, enabled, deleted, creator, create_time, update_time
            ) VALUES (
                rec.tenant_id, 'standard_work', 'step-structure', true, false, 'V368', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            );
        END IF;

        SELECT id INTO v_field_id FROM dynamicbusiness.dynamic_field
        WHERE tenant_id = rec.tenant_id AND code = 'step_tree_json' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_field_id IS NOT NULL AND NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
            WHERE tenant_id = rec.tenant_id AND entity_type_code = 'standard_work'
              AND field_code = 'step_tree_json' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                entity_type_code, field_code, field_name, data_type, required, description,
                type_config, sort_order, status, creator, updater, tenant_id, library_field_id,
                is_searchable, is_filterable, is_sortable
            ) VALUES (
                'standard_work', 'step_tree_json', '步骤树', 'JSON', false,
                '这一条作业的做法。步骤说明写动作和合格指标，详细说明写危险和控制。',
                '{"allowMixed":false,"editorKind":"step_nodes","editVisible":false,"packMethods":[],"createVisible":false,"detailVisible":false,"hangableTypeCodes":["action"]}'::jsonb,
                930, 1, 'V368', 'V368', rec.tenant_id, v_field_id, false, false, false
            );
        END IF;
        IF v_field_id IS NOT NULL AND v_model_id IS NOT NULL AND NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment
            WHERE tenant_id = rec.tenant_id AND model_id = v_model_id
              AND field_code = 'step_tree_json' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            ) VALUES (
                v_model_id, v_field_id, false, 930, 'V368', 'V368', false, rec.tenant_id,
                'MODEL-standard-work', 'step_tree_json', false, false, false
            );
        END IF;
        IF to_regclass('dynamicbusiness.' || v_table) IS NOT NULL THEN
            EXECUTE format(
                'ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS step_tree_json jsonb NOT NULL DEFAULT ''[]''::jsonb',
                v_table);
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = 'jsa_steps' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_field (
                code, name, type, description, source, status, creator, updater, deleted, tenant_id, governance_status
            ) VALUES (
                'jsa_steps', '工作安全分析', 'LONG_TEXT',
                '每一行写一步：步骤|危险|控制。没有写全不能提交许可。',
                'USER', 1, 'V368', 'V368', false, rec.tenant_id, 'COMPANY'
            );
        END IF;
        SELECT id INTO v_field_id FROM dynamicbusiness.dynamic_field
        WHERE tenant_id = rec.tenant_id AND code = 'jsa_steps' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_field_id IS NOT NULL AND NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
            WHERE tenant_id = rec.tenant_id AND entity_type_code = 'work_permit'
              AND field_code = 'jsa_steps' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                entity_type_code, field_code, field_name, data_type, required, description,
                sort_order, status, creator, updater, tenant_id, library_field_id,
                is_searchable, is_filterable, is_sortable
            ) VALUES (
                'work_permit', 'jsa_steps', '工作安全分析', 'LONG_TEXT', true,
                '每一行写一步：步骤|危险|控制。',
                30, 1, 'V368', 'V368', rec.tenant_id, v_field_id, false, false, false
            );
        END IF;
        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible
        )
        SELECT model.id, v_field_id, true, 30, 'V368', 'V368', false, rec.tenant_id,
               model.code, 'jsa_steps', true, true, true
        FROM dynamicbusiness.dynamic_model model
        WHERE model.tenant_id = rec.tenant_id AND model.entity_type_code = 'work_permit'
          AND model.deleted = false AND v_field_id IS NOT NULL
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
              WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                AND own.field_code = 'jsa_steps' AND own.deleted = false
          );
        v_table := 'ent_work_permit_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NOT NULL THEN
            EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS jsa_steps text', v_table);
        END IF;
    END LOOP;
END $$;

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET type_config = jsonb_set(
        jsonb_set(COALESCE(type_config, '{}'::jsonb), '{allowMixed}', 'true'::jsonb, true),
        '{hangableTypeCodes}',
        COALESCE(type_config -> 'hangableTypeCodes', '[]'::jsonb) || '["standard_work"]'::jsonb,
        true
    ),
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'sop'
  AND field_code = 'step_tree_json'
  AND NOT (COALESCE(type_config -> 'hangableTypeCodes', '[]'::jsonb) ? 'standard_work');

UPDATE dynamicbusiness.dynamic_operation
SET criteria = criteria || '[{"rule":"jsa_ready","message":"请先写下工作安全分析"}]'::jsonb,
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'work_permit'
  AND operation_code IN ('submit', 'approve_with_scheme')
  AND criteria::text NOT LIKE '%jsa_ready%';

UPDATE dynamicbusiness.dynamic_operation
SET criteria = criteria || '[{"rule":"jsa_ready","message":"请先写下工作安全分析"}]'::jsonb,
    update_time = CURRENT_TIMESTAMP
WHERE deleted = true
  AND entity_type_code = 'work_permit'
  AND operation_code = 'approve_with_scheme'
  AND criteria::text NOT LIKE '%jsa_ready%';

DELETE FROM dynamicbusiness.model_crud_form_definition
WHERE entity_type_code IN ('work_permit', 'standard_work');
