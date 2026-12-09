-- 顶栏「作业管理」增加「作业申请」。
-- 外部施工单位补申请账号，记下这家单位自己申请时用的登录账号。
-- 已保存菜单的租户，把这一项放在作业管理下面的第一位。
-- 已经勾过作业管理页面的角色，补上这一页的填写。
-- 不管什么：不给没有申请账号的单位编一个账号。打开申请页不写单位。

SET search_path TO dynamicbusiness;

CREATE OR REPLACE FUNCTION dynamicbusiness.v466_field(
    p_tenant bigint, p_code text, p_name text, p_type text, p_options text
) RETURNS bigint
LANGUAGE plpgsql
AS $$
DECLARE
    v_id bigint;
    v_src bigint;
BEGIN
    SELECT id INTO v_id
    FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND code = p_code AND deleted = false
    ORDER BY id LIMIT 1;
    IF v_id IS NOT NULL THEN
        UPDATE dynamicbusiness.dynamic_field
        SET name = p_name, type = p_type, description = p_name,
            options = COALESCE(p_options, options),
            updater = 'V466', update_time = CURRENT_TIMESTAMP
        WHERE id = v_id;
        RETURN v_id;
    END IF;
    SELECT id INTO v_src
    FROM dynamicbusiness.dynamic_field
    WHERE tenant_id = p_tenant AND deleted = false
    ORDER BY id LIMIT 1;
    IF v_src IS NULL THEN
        RETURN NULL;
    END IF;
    CREATE TEMP TABLE v466_field ON COMMIT DROP AS
        SELECT * FROM dynamicbusiness.dynamic_field WHERE id = v_src;
    UPDATE v466_field SET
        id = nextval('dynamicbusiness.dynamic_field_id_seq'),
        code = p_code, name = p_name, type = p_type, description = p_name,
        options = p_options, creator = 'V466', updater = 'V466',
        create_time = CURRENT_TIMESTAMP, update_time = CURRENT_TIMESTAMP,
        deleted = false, tenant_id = p_tenant;
    INSERT INTO dynamicbusiness.dynamic_field SELECT * FROM v466_field;
    SELECT id INTO v_id FROM v466_field;
    DROP TABLE v466_field;
    RETURN v_id;
END;
$$;

DO $$
DECLARE
    rec record;
    v_field bigint;
    v_table text;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'external_contractor'
    LOOP
        v_table := 'ent_external_contractor_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NOT NULL THEN
            EXECUTE format(
                'ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS apply_user_id bigint',
                v_table
            );
        END IF;
        v_field := dynamicbusiness.v466_field(
            rec.tenant_id, 'apply_user_id', '申请账号', 'ENTITY_REF', 'dynamic-entity:user_account'
        );
        IF v_field IS NULL THEN
            CONTINUE;
        END IF;
        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
            WHERE tenant_id = rec.tenant_id AND entity_type_code = 'external_contractor'
              AND field_code = 'apply_user_id' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                entity_type_code, field_code, field_name, data_type, required, description,
                sort_order, status, creator, updater, tenant_id, library_field_id,
                is_searchable, is_filterable, is_sortable
            ) VALUES (
                'external_contractor', 'apply_user_id', '申请账号', 'REF', false,
                '申请账号', 30, 1, 'V466', 'V466', rec.tenant_id, v_field,
                false, true, false
            );
        END IF;
        INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
            model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
            model_code, field_code, create_visible, edit_visible, detail_visible, target_entity_type
        )
        SELECT model.id, v_field, false, 30, 'V466', 'V466', false, rec.tenant_id,
               'MODEL-external-contractor', 'apply_user_id', true, true, true, 'user_account'
        FROM dynamicbusiness.dynamic_model model
        WHERE model.tenant_id = rec.tenant_id
          AND model.code = 'MODEL-external-contractor'
          AND model.deleted = false
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
              WHERE own.tenant_id = rec.tenant_id AND own.model_id = model.id
                AND own.field_code = 'apply_user_id' AND own.deleted = false
          );
    END LOOP;
END;
$$;

DROP FUNCTION dynamicbusiness.v466_field(bigint, text, text, text, text);

UPDATE tenant_capability_pack
SET opened_page_codes = opened_page_codes || ',work-apply',
    updater = 'V466',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND pack_code = 'work-management'
  AND opened_page_codes IS NOT NULL
  AND opened_page_codes <> ''
  AND position('work-apply' IN opened_page_codes) = 0;

UPDATE tenant_portal_menu AS child
SET sort = child.sort + 1,
    updater = 'V466',
    update_time = CURRENT_TIMESTAMP
WHERE child.deleted = false
  AND EXISTS (
      SELECT 1
      FROM tenant_portal_menu parent
      WHERE parent.deleted = false
        AND parent.id = child.parent_id
        AND parent.tenant_id = child.tenant_id
        AND parent.parent_id IS NULL
        AND (parent.page_code IS NULL OR parent.page_code = '')
        AND parent.title = '作业管理'
        AND NOT EXISTS (
            SELECT 1
            FROM tenant_portal_menu existing
            WHERE existing.deleted = false
              AND existing.tenant_id = parent.tenant_id
              AND existing.page_code = 'work-apply'
        )
  );

INSERT INTO tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT parent.tenant_id, parent.id, '作业申请', 'work-apply', 0, 'V466', 'V466', false
FROM tenant_portal_menu parent
WHERE parent.deleted = false
  AND parent.parent_id IS NULL
  AND (parent.page_code IS NULL OR parent.page_code = '')
  AND parent.title = '作业管理'
  AND NOT EXISTS (
      SELECT 1 FROM tenant_portal_menu own
      WHERE own.tenant_id = parent.tenant_id AND own.deleted = false
        AND own.page_code = 'work-apply'
  );

INSERT INTO dynamic_page_role_grant (
    role_id, page_code, action, creator, updater, tenant_id
)
SELECT DISTINCT g.role_id, 'work-apply', 'view', 'V466', 'V466', g.tenant_id
FROM dynamic_page_role_grant g
WHERE g.deleted = false
  AND g.action = 'view'
  AND g.page_code IN (
      'work-permit', 'work-standard-work', 'work-external-contractor', 'work-permit-type'
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_page_role_grant own
      WHERE own.deleted = false
        AND own.role_id = g.role_id
        AND own.tenant_id = g.tenant_id
        AND own.page_code = 'work-apply'
        AND own.action = 'view'
  );
