-- 分类栏不展示编码以 _root 结尾、且没有下级的那一个根。
-- 作业库和作业许可各补一个能看见的分类，标准作业挂到作业库这个分类上。
-- 已有同编码分类时不重复建，也不改已经挂好的记录。

DO $$
DECLARE
    rec record;
    v_root bigint;
    v_child bigint;
    v_model bigint;
    v_rel text;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        SELECT id INTO v_root FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work_root' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_root IS NULL THEN
            RAISE EXCEPTION '作业库缺少根分类，租户 %', rec.tenant_id;
        END IF;
        IF (SELECT tree_path FROM dynamicbusiness.dynamic_category WHERE id = v_root) IS NULL THEN
            UPDATE dynamicbusiness.dynamic_category
            SET tree_path = '/' || v_root::text || '/', updater = 'V367', update_time = CURRENT_TIMESTAMP
            WHERE id = v_root;
        END IF;

        SELECT id INTO v_child FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'standard_work_folder' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_child IS NULL THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code)
            VALUES (
                v_root, '标准作业', 'standard_work_folder', 'standard_work', 2, 1, 1, '供方案选用的标准作业',
                'V367', 'V367', false, rec.tenant_id, 'standard_work_root')
            RETURNING id INTO v_child;
            UPDATE dynamicbusiness.dynamic_category
            SET tree_path = '/' || v_root::text || '/' || v_child::text || '/'
            WHERE id = v_child;
        END IF;

        SELECT id INTO v_model FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-standard-work' AND deleted = false
        ORDER BY id LIMIT 1;

        v_rel := 'dynamic_entity_category_relation_t' || rec.tenant_id::text;
        EXECUTE format($c$
            INSERT INTO dynamicbusiness.%I (
                entity_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id)
            SELECT e.id, $1, 'standard_work', e.sort, 'V367', 'V367', false, $2
            FROM dynamicbusiness.%I e
            WHERE e.deleted = false AND e.tenant_id = $2
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.entity_id = e.id AND own.category_id = $1
              )
        $c$, v_rel, 'ent_standard_work_t' || rec.tenant_id::text, v_rel)
        USING v_child, rec.tenant_id;

        IF v_model IS NOT NULL THEN
            INSERT INTO dynamicbusiness.dynamic_model_category_relation (
                model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                model_code, category_code)
            SELECT v_model, v_child, 'standard_work', 1, 'V367', 'V367', false, rec.tenant_id,
                   'MODEL-standard-work', 'standard_work_folder'
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
                WHERE own.deleted = false AND own.tenant_id = rec.tenant_id
                  AND own.model_code = 'MODEL-standard-work' AND own.category_code = 'standard_work_folder'
            );
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code)
                SELECT $1, $2, 'standard_work', 1, 'V367', 'V367', false, $3,
                       'MODEL-standard-work', 'standard_work_folder'
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.model_code = 'MODEL-standard-work'
                      AND own.category_code = 'standard_work_folder'
                )
            $c$, 'dynamic_model_category_relation_t' || rec.tenant_id::text,
                 'dynamic_model_category_relation_t' || rec.tenant_id::text)
            USING v_model, v_child, rec.tenant_id;
        END IF;

        SELECT id INTO v_root FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'work_permit_root' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_root IS NULL THEN
            CONTINUE;
        END IF;
        SELECT id INTO v_child FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND code = 'work_permit_folder' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_child IS NULL THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status, description,
                creator, updater, deleted, tenant_id, parent_code)
            VALUES (
                v_root, '作业许可', 'work_permit_folder', 'work_permit', 2, 1, 1, '某一份方案办出来的许可',
                'V367', 'V367', false, rec.tenant_id, 'work_permit_root')
            RETURNING id INTO v_child;
            UPDATE dynamicbusiness.dynamic_category
            SET tree_path = '/' || v_root::text || '/' || v_child::text || '/'
            WHERE id = v_child;
        END IF;

        SELECT id INTO v_model FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-work-permit' AND deleted = false
        ORDER BY id LIMIT 1;
        IF v_model IS NOT NULL THEN
            INSERT INTO dynamicbusiness.dynamic_model_category_relation (
                model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                model_code, category_code)
            SELECT v_model, v_child, 'work_permit', 1, 'V367', 'V367', false, rec.tenant_id,
                   'MODEL-work-permit', 'work_permit_folder'
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
                WHERE own.deleted = false AND own.tenant_id = rec.tenant_id
                  AND own.model_code = 'MODEL-work-permit' AND own.category_code = 'work_permit_folder'
            );
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code)
                SELECT $1, $2, 'work_permit', 1, 'V367', 'V367', false, $3,
                       'MODEL-work-permit', 'work_permit_folder'
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.%I own
                    WHERE own.deleted = false AND own.model_code = 'MODEL-work-permit'
                      AND own.category_code = 'work_permit_folder'
                )
            $c$, 'dynamic_model_category_relation_t' || rec.tenant_id::text,
                 'dynamic_model_category_relation_t' || rec.tenant_id::text)
            USING v_model, v_child, rec.tenant_id;
        END IF;
    END LOOP;
END $$;
