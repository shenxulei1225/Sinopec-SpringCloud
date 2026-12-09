-- 单位资质、人员资质：把已讨论的政府规定资质做成可见分类、型号和一条类型记录。
-- 管什么：左侧分类能列出每一种资质；对象栏能列出同名的类型记录；补上电工证、起重指挥证、司索证。
-- 不管什么：不代表某家单位或某个人已经领到这张证。类型记录不写所属单位、不写持证人。
-- 禁止：打开页面时补写。禁止把已删除的联调数据恢复。

DO $$
DECLARE
    rec record;
    spec record;
    v_table text;
    v_model_rel text;
    v_entity_rel text;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'person_certificate'
    LOOP
        FOR spec IN
            SELECT * FROM (VALUES
                ('cert-electrician', '电工证', '临时用电', 6),
                ('cert-lift-signal', '起重指挥证', '吊装指挥', 7),
                ('cert-rigger', '司索证', '吊装司索', 8)
            ) AS t(code, name, allowed_work, sort)
        LOOP
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model
                WHERE tenant_id = rec.tenant_id AND code = spec.code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_model (
                    code, name, entity_type_code, description, status, sort,
                    creator, updater, deleted, tenant_id, governance_status
                ) VALUES (
                    spec.code, spec.name, 'person_certificate', spec.name, 1, spec.sort,
                    'V455', 'V455', false, rec.tenant_id, 'COMPANY'
                );
            END IF;

            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible, default_value
            )
            SELECT newer.id, src.field_id, src.required, src.sort, 'V455', 'V455', false, rec.tenant_id,
                   spec.code, src.field_code, src.create_visible, src.edit_visible, src.detail_visible, src.default_value
            FROM dynamicbusiness.dynamic_model newer
            JOIN dynamicbusiness.dynamic_model_field_assignment src
              ON src.tenant_id = rec.tenant_id AND src.model_code = 'cert-welder' AND src.deleted = false
            WHERE newer.tenant_id = rec.tenant_id AND newer.code = spec.code AND newer.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                  WHERE own.tenant_id = rec.tenant_id AND own.model_id = newer.id
                    AND own.field_code = src.field_code AND own.deleted = false
              );

            UPDATE dynamicbusiness.dynamic_model_field_assignment
            SET default_value = spec.allowed_work,
                required = false,
                create_visible = false,
                edit_visible = false,
                detail_visible = true,
                updater = 'V455',
                update_time = CURRENT_TIMESTAMP
            WHERE tenant_id = rec.tenant_id AND model_code = spec.code
              AND field_code = 'certificate_work_range' AND deleted = false;
        END LOOP;

        UPDATE dynamicbusiness.dynamic_model_field_assignment
        SET required = false, create_visible = false, edit_visible = false, detail_visible = false,
            updater = 'V455', update_time = CURRENT_TIMESTAMP
        WHERE tenant_id = rec.tenant_id AND field_code = 'person_id' AND deleted = false
          AND model_code IN ('cert-electrician', 'cert-lift-signal', 'cert-rigger');
    END LOOP;

    FOR rec IN
        SELECT DISTINCT tenant_id, code AS entity_type_code
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code IN ('unit_qualification', 'person_certificate')
    LOOP
        INSERT INTO dynamicbusiness.dynamic_category (
            parent_id, name, code, category_type_code, level, sort, status, description,
            creator, updater, deleted, tenant_id, parent_code
        )
        SELECT root.id, model.name, model.code, rec.entity_type_code, 2, COALESCE(model.sort, 0), 1, model.name,
               'V455', 'V455', false, rec.tenant_id, root.code
        FROM dynamicbusiness.dynamic_model model
        JOIN dynamicbusiness.dynamic_category root
          ON root.tenant_id = rec.tenant_id
         AND root.code = rec.entity_type_code || '_root'
         AND root.deleted = false
        WHERE model.tenant_id = rec.tenant_id
          AND model.entity_type_code = rec.entity_type_code
          AND model.deleted = false
          AND model.status = 1
          AND model.code <> 'MODEL-person-certificate'
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_category own
              WHERE own.tenant_id = rec.tenant_id AND own.code = model.code AND own.deleted = false
          );

        UPDATE dynamicbusiness.dynamic_category child
        SET tree_path = root.tree_path || child.id::text || '/',
            updater = 'V455',
            update_time = CURRENT_TIMESTAMP
        FROM dynamicbusiness.dynamic_category root
        WHERE child.tenant_id = rec.tenant_id
          AND root.tenant_id = rec.tenant_id
          AND child.parent_id = root.id
          AND root.code = rec.entity_type_code || '_root'
          AND child.deleted = false AND root.deleted = false
          AND child.creator = 'V455'
          AND (child.tree_path IS NULL OR btrim(child.tree_path) = '');

        INSERT INTO dynamicbusiness.dynamic_model_category_relation (
            model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
            model_code, category_code
        )
        SELECT model.id, category.id, model.entity_type_code, COALESCE(model.sort, 0),
               'V455', 'V455', false, model.tenant_id, model.code, category.code
        FROM dynamicbusiness.dynamic_model model
        JOIN dynamicbusiness.dynamic_category category
          ON category.tenant_id = model.tenant_id
         AND category.code = model.code
         AND category.category_type_code = model.entity_type_code
         AND category.deleted = false
        WHERE model.tenant_id = rec.tenant_id
          AND model.entity_type_code = rec.entity_type_code
          AND model.deleted = false
          AND model.code <> 'MODEL-person-certificate'
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation own
              WHERE own.tenant_id = model.tenant_id
                AND own.model_code = model.code
                AND own.category_code = category.code
                AND own.entity_type_code = model.entity_type_code
                AND own.deleted = false
          );

        v_model_rel := 'dynamic_model_category_relation_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_model_rel) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                    model_code, category_code
                )
                SELECT model.id, category.id, model.entity_type_code, COALESCE(model.sort, 0),
                       'V455', 'V455', false, model.tenant_id, model.code, category.code
                FROM dynamicbusiness.dynamic_model model
                JOIN dynamicbusiness.dynamic_category category
                  ON category.tenant_id = model.tenant_id
                 AND category.code = model.code
                 AND category.category_type_code = model.entity_type_code
                 AND category.deleted = false
                WHERE model.tenant_id = %s
                  AND model.entity_type_code = %L
                  AND model.deleted = false
                  AND model.code <> 'MODEL-person-certificate'
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.tenant_id = model.tenant_id
                        AND own.model_code = model.code
                        AND own.category_code = category.code
                        AND own.entity_type_code = model.entity_type_code
                        AND own.deleted = false
                  )
            $c$, v_model_rel, rec.tenant_id, rec.entity_type_code, v_model_rel);
        END IF;

        v_table := 'ent_' || rec.entity_type_code || '_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;

        IF rec.entity_type_code = 'person_certificate' THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    tenant_id, entity_type_code, model_id, name, code, status, custom_fields,
                    creator, updater, deleted, certificate_work_range
                )
                SELECT %s, 'person_certificate', model.id, model.name, model.code, 1, '{}'::jsonb,
                       'V455', 'V455', false, assign.default_value
                FROM dynamicbusiness.dynamic_model model
                LEFT JOIN dynamicbusiness.dynamic_model_field_assignment assign
                  ON assign.tenant_id = model.tenant_id AND assign.model_id = model.id
                 AND assign.field_code = 'certificate_work_range' AND assign.deleted = false
                WHERE model.tenant_id = %s AND model.deleted = false AND model.status = 1
                  AND model.entity_type_code = 'person_certificate'
                  AND model.code <> 'MODEL-person-certificate'
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.deleted = false AND own.code = model.code
                  )
            $c$, v_table, rec.tenant_id, rec.tenant_id, v_table);
        ELSE
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    tenant_id, entity_type_code, model_id, name, code, status, custom_fields,
                    creator, updater, deleted
                )
                SELECT %s, 'unit_qualification', model.id, model.name, model.code, 1, '{}'::jsonb,
                       'V455', 'V455', false
                FROM dynamicbusiness.dynamic_model model
                WHERE model.tenant_id = %s AND model.deleted = false AND model.status = 1
                  AND model.entity_type_code = 'unit_qualification'
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.deleted = false AND own.code = model.code
                  )
            $c$, v_table, rec.tenant_id, rec.tenant_id, v_table);
        END IF;

        v_entity_rel := 'dynamic_entity_category_relation_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_entity_rel) IS NOT NULL THEN
            EXECUTE format($c$
                INSERT INTO dynamicbusiness.%I (
                    entity_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id
                )
                SELECT entity.id, category.id, %L, COALESCE(category.sort, 0),
                       'V455', 'V455', false, %s
                FROM dynamicbusiness.%I entity
                JOIN dynamicbusiness.dynamic_category category
                  ON category.tenant_id = %s
                 AND category.code = entity.code
                 AND category.category_type_code = %L
                 AND category.deleted = false
                WHERE entity.deleted = false
                  AND entity.creator = 'V455'
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.tenant_id = %s AND own.deleted = false
                        AND own.entity_id = entity.id AND own.category_id = category.id
                        AND own.entity_type_code = %L
                  )
            $c$, v_entity_rel, rec.entity_type_code, rec.tenant_id, v_table, rec.tenant_id,
                 rec.entity_type_code, v_entity_rel, rec.tenant_id, rec.entity_type_code);
        END IF;
    END LOOP;
END $$;
