-- 紧急通讯录：单独一本数据目录。
-- 分类树按已经写下的组织机构和部门来建，不另造一套组织。
-- 一行是一个联系人，或一部没有姓名的值班电话。
-- 人仍是人员管理里的那个人。应急岗位只记通讯录上的 A角 / B角。
-- 不按预案拆行，也不写入应急指挥人员配置。

SET search_path TO dynamicbusiness;

DO $$
DECLARE
    rec record;
    v_table text;
    v_user_table text;
    v_dept_table text;
    v_org_table text;
    v_rel_table text;
    v_model_rel text;
    v_field_pk bigint;
    v_model_pk bigint;
    v_src_data bigint;
    v_src_model bigint;
    v_data bigint;
    v_model_layout bigint;
    v_row record;
    v_rel record;
    v_props bigint;
    v_root bigint;
    spec record;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'emergentcy_plan'
    LOOP
        v_table := 'ent_emergency_contact_t' || rec.tenant_id::text;
        v_user_table := 'ent_user_account_t' || rec.tenant_id::text;
        v_dept_table := 'ent_department_t' || rec.tenant_id::text;
        v_org_table := 'ent_organization_t' || rec.tenant_id::text;
        v_rel_table := 'dynamic_entity_category_relation_t' || rec.tenant_id::text;
        v_model_rel := 'dynamic_model_category_relation_t' || rec.tenant_id::text;

        EXECUTE format($c$
            CREATE TABLE IF NOT EXISTS dynamicbusiness.%I (
                id bigserial PRIMARY KEY,
                tenant_id bigint NOT NULL DEFAULT %s,
                entity_type_code varchar(64) NOT NULL DEFAULT 'emergency_contact',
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
                department_id bigint,
                person_id bigint,
                post_role varchar(32),
                mobile varchar(32),
                landline varchar(32),
                remark varchar(255)
            )$c$, v_table, rec.tenant_id::text);
        EXECUTE format(
            'CREATE UNIQUE INDEX IF NOT EXISTS %I ON dynamicbusiness.%I (tenant_id, code) WHERE deleted = false',
            'uk_' || v_table || '_code', v_table);

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'emergency_contact' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_entity_type (
                code, name, description, alias, sort, status, type_level, association_fields,
                storage_type, dedicated_table_name, enable_rule_engine, creator, updater, deleted,
                tenant_id, group_name, entry_kind, model_workbench_mode
            )
            SELECT 'emergency_contact', '紧急通讯录',
                   '按组织机构和部门列出应急联系人和值班电话',
                   '紧急通讯录',
                   COALESCE((SELECT MAX(sort) FROM dynamicbusiness.dynamic_entity_type
                             WHERE tenant_id = rec.tenant_id AND deleted = false), 0) + 1,
                   'active', 'USER', '{}'::jsonb, 'DEDICATED', v_table, false,
                   'V403', 'V403', false, rec.tenant_id, '应急管理', 'NATIVE', 'MULTI';
        END IF;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_model
            WHERE tenant_id = rec.tenant_id AND code = 'MODEL-emergency-contact' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_model (
                code, name, entity_type_code, description, status, sort,
                creator, updater, deleted, tenant_id, governance_status
            ) VALUES (
                'MODEL-emergency-contact', '紧急通讯录', 'emergency_contact',
                '紧急通讯录', 1, 0, 'V403', 'V403', false, rec.tenant_id, 'COMPANY'
            );
        END IF;

        SELECT id INTO v_model_pk
        FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND code = 'MODEL-emergency-contact' AND deleted = false
        ORDER BY id LIMIT 1;

        FOR spec IN
            SELECT * FROM (VALUES
                ('organization_id', '所属组织', 'REF', 1),
                ('department_id', '所属部门', 'REF', 2),
                ('person_id', '人员', 'REF', 3),
                ('post_role', '应急岗位', 'STRING', 4),
                ('mobile', '手机', 'TEXT', 5),
                ('landline', '座机', 'TEXT', 6),
                ('remark', '备注', 'TEXT', 7)
            ) AS t(field_code, field_name, data_type, sort_order)
        LOOP
            SELECT id INTO v_field_pk FROM dynamicbusiness.dynamic_field
            WHERE tenant_id = rec.tenant_id AND code = spec.field_code AND deleted = false
            ORDER BY id LIMIT 1;
            IF v_field_pk IS NULL THEN
                INSERT INTO dynamicbusiness.dynamic_field (
                    code, name, type, description, source, status, creator, updater, deleted, tenant_id, governance_status
                ) VALUES (
                    spec.field_code, spec.field_name,
                    CASE WHEN spec.data_type = 'REF' THEN 'ENTITY_REF' ELSE 'TEXT' END,
                    spec.field_name, 'USER', 1,
                    'V403', 'V403', false, rec.tenant_id, 'COMPANY'
                ) RETURNING id INTO v_field_pk;
            END IF;
            IF NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field
                WHERE tenant_id = rec.tenant_id AND entity_type_code = 'emergency_contact'
                  AND field_code = spec.field_code AND deleted = false
            ) THEN
                INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
                    entity_type_code, field_code, field_name, data_type, required, description,
                    sort_order, status, creator, updater, tenant_id, library_field_id,
                    is_searchable, is_filterable, is_sortable
                ) VALUES (
                    'emergency_contact', spec.field_code, spec.field_name, spec.data_type, false,
                    spec.field_name, spec.sort_order, 1, 'V403', 'V403', rec.tenant_id, v_field_pk,
                    spec.field_code IN ('mobile', 'post_role'), true, false
                );
            END IF;
            INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
                model_id, field_id, required, sort, creator, updater, deleted, tenant_id,
                model_code, field_code, create_visible, edit_visible, detail_visible
            )
            SELECT v_model_pk, v_field_pk, false, spec.sort_order, 'V403', 'V403', false, rec.tenant_id,
                   'MODEL-emergency-contact', spec.field_code, true, true, true
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
                WHERE own.tenant_id = rec.tenant_id AND own.model_id = v_model_pk
                  AND own.field_code = spec.field_code AND own.deleted = false
            );
        END LOOP;

        IF NOT EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_category_type
            WHERE tenant_id = rec.tenant_id AND category_type_code = 'emergency_contact' AND deleted = false
        ) THEN
            INSERT INTO dynamicbusiness.dynamic_category_type (
                category_type_code, name, description, status, creator, updater, deleted, tenant_id,
                category_mode, entity_association_mode
            ) VALUES (
                'emergency_contact', '紧急通讯录',
                '按组织机构和部门列出紧急通讯录',
                1, 'V403', 'V403', false, rec.tenant_id, 'SIMPLE', 'MULTI'
            );
        END IF;

        -- 工程技术部的 B 角李元，通讯录里有手机，人员目录里还没有这个人。
        EXECUTE format($q$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, domain, name, code, parent_id, sort, status,
                custom_fields, creator, updater, deleted, mobile, department_id
            )
            SELECT u.tenant_id, u.entity_type_code, u.model_id, u.domain, '李元',
                   'plan-contact-18627025508', 0, 0, 1, '{}'::jsonb,
                   'V403', 'V403', false, '18627025508', u.department_id
            FROM dynamicbusiness.%I u
            JOIN dynamicbusiness.%I d ON d.id = u.department_id AND d.deleted = false AND d.tenant_id = u.tenant_id
            JOIN dynamicbusiness.%I o ON o.id = d.organization_id AND o.deleted = false AND o.tenant_id = u.tenant_id
            WHERE u.deleted = false AND u.tenant_id = %s
              AND o.name = '国家管网集团建设项目管理分公司'
              AND d.name = '工程技术部'
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = %s AND own.mobile = '18627025508'
              )
            LIMIT 1
        $q$, v_user_table, v_user_table, v_dept_table, v_org_table, rec.tenant_id, v_user_table, rec.tenant_id);

        EXECUTE format($q$
            CREATE TEMP TABLE ec_org ON COMMIT DROP AS
            WITH RECURSIVE people AS (
                SELECT DISTINCT d.organization_id AS org_id
                FROM dynamicbusiness.%I u
                JOIN dynamicbusiness.%I d ON d.id = u.department_id AND d.deleted = false AND d.tenant_id = u.tenant_id
                WHERE u.deleted = false AND u.tenant_id = %s
                  AND u.department_id IS NOT NULL
                  AND (
                      u.creator = 'plan-contact'
                      OR u.mobile = '18627025508'
                      OR (u.name, u.mobile) IN (
                          ('冯庆善','18031636226'),
                          ('沈琛','13911375688'),
                          ('闫宝东','13910621581'),
                          ('闫彦','15801379227'),
                          ('丁建林','13701256622'),
                          ('赵忠勋','13501362201'),
                          ('李建康','13911378500'),
                          ('李荡','13901133226')
                      )
                  )
            ),
            duty AS (
                SELECT d.organization_id AS org_id
                FROM dynamicbusiness.%I d
                WHERE d.deleted = false AND d.tenant_id = %s
                  AND d.name IN ('集团应急值班室', '生产部应急中心')
            ),
            seeds AS (
                SELECT org_id FROM people
                UNION
                SELECT org_id FROM duty
                UNION
                SELECT o.id
                FROM dynamicbusiness.%I o
                WHERE o.deleted = false AND o.tenant_id = %s
                  AND o.name = '国家管网集团建设项目管理分公司'
            ),
            up AS (
                SELECT o.id, o.parent_id, o.name
                FROM dynamicbusiness.%I o
                JOIN seeds s ON s.org_id = o.id
                WHERE o.deleted = false AND o.tenant_id = %s
                UNION
                SELECT p.id, p.parent_id, p.name
                FROM dynamicbusiness.%I p
                JOIN up ON up.parent_id = p.id AND up.parent_id <> 0
                WHERE p.deleted = false AND p.tenant_id = %s
            )
            SELECT DISTINCT id, parent_id, name FROM up
        $q$, v_user_table, v_dept_table, rec.tenant_id,
             v_dept_table, rec.tenant_id,
             v_org_table, rec.tenant_id,
             v_org_table, rec.tenant_id,
             v_org_table, rec.tenant_id);

        EXECUTE format($q$
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status,
                creator, updater, deleted, tenant_id
            )
            SELECT NULL, o.name, 'ec-org-' || o.id::text, 'emergency_contact', 1, o.id::int, 1,
                   'V403', 'V403', false, %s
            FROM ec_org o
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_category c
                WHERE c.deleted = false AND c.tenant_id = %s
                  AND c.category_type_code = 'emergency_contact'
                  AND c.code = 'ec-org-' || o.id::text
            )
        $q$, rec.tenant_id, rec.tenant_id);

        EXECUTE format($q$
            UPDATE dynamicbusiness.dynamic_category child
            SET parent_id = parent_cat.id
            FROM ec_org o
            JOIN dynamicbusiness.dynamic_category parent_cat
              ON parent_cat.deleted = false
             AND parent_cat.tenant_id = %s
             AND parent_cat.category_type_code = 'emergency_contact'
             AND parent_cat.code = 'ec-org-' || o.parent_id::text
            WHERE child.deleted = false
              AND child.tenant_id = %s
              AND child.category_type_code = 'emergency_contact'
              AND child.code = 'ec-org-' || o.id::text
              AND o.parent_id IS NOT NULL
              AND o.parent_id <> 0
        $q$, rec.tenant_id, rec.tenant_id);

        EXECUTE format($q$
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status,
                creator, updater, deleted, tenant_id
            )
            SELECT org_cat.id, d.name, 'ec-dept-' || d.id::text, 'emergency_contact', 2, d.id::int, 1,
                   'V403', 'V403', false, %s
            FROM (
                SELECT DISTINCT u.department_id AS dept_id
                FROM dynamicbusiness.%I u
                WHERE u.deleted = false AND u.tenant_id = %s
                  AND u.department_id IS NOT NULL
                  AND (
                      u.creator = 'plan-contact'
                      OR u.mobile = '18627025508'
                      OR (u.name, u.mobile) IN (
                          ('冯庆善','18031636226'),
                          ('沈琛','13911375688'),
                          ('闫宝东','13910621581'),
                          ('闫彦','15801379227'),
                          ('丁建林','13701256622'),
                          ('赵忠勋','13501362201'),
                          ('李建康','13911378500'),
                          ('李荡','13901133226')
                      )
                  )
                UNION
                SELECT d.id
                FROM dynamicbusiness.%I d
                WHERE d.deleted = false AND d.tenant_id = %s
                  AND d.name IN ('集团应急值班室', '生产部应急中心')
            ) src
            JOIN dynamicbusiness.%I d ON d.id = src.dept_id AND d.deleted = false
            JOIN dynamicbusiness.%I org_row
              ON org_row.id = d.organization_id AND org_row.deleted = false
            JOIN dynamicbusiness.dynamic_category org_cat
              ON org_cat.deleted = false AND org_cat.tenant_id = %s
             AND org_cat.category_type_code = 'emergency_contact'
             AND org_cat.code = 'ec-org-' || d.organization_id::text
            WHERE d.name <> org_row.name
              AND NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_category own
                WHERE own.deleted = false AND own.tenant_id = %s
                  AND own.category_type_code = 'emergency_contact'
                  AND own.code = 'ec-dept-' || d.id::text
            )
        $q$, rec.tenant_id, v_user_table, rec.tenant_id, v_dept_table, rec.tenant_id,
             v_dept_table, v_org_table, rec.tenant_id, rec.tenant_id);

        UPDATE dynamicbusiness.dynamic_category c
        SET tree_path = sub.path, level = sub.lvl
        FROM (
            WITH RECURSIVE walk AS (
                SELECT id, 1 AS lvl, '/' || id::text || '/' AS path
                FROM dynamicbusiness.dynamic_category
                WHERE deleted = false AND tenant_id = rec.tenant_id
                  AND category_type_code = 'emergency_contact'
                  AND parent_id IS NULL
                UNION ALL
                SELECT child.id, walk.lvl + 1, walk.path || child.id::text || '/'
                FROM dynamicbusiness.dynamic_category child
                JOIN walk ON child.parent_id = walk.id
                WHERE child.deleted = false AND child.tenant_id = rec.tenant_id
                  AND child.category_type_code = 'emergency_contact'
            )
            SELECT id, lvl, path FROM walk
        ) sub
        WHERE c.id = sub.id;

        SELECT id INTO v_root
        FROM dynamicbusiness.dynamic_category
        WHERE deleted = false AND tenant_id = rec.tenant_id
          AND category_type_code = 'emergency_contact'
          AND parent_id IS NULL
        ORDER BY CASE WHEN name = '国家管网集团' THEN 0 ELSE 1 END, id
        LIMIT 1;
        IF v_root IS NOT NULL THEN
            UPDATE dynamicbusiness.dynamic_category_type
            SET top_level_category_id = v_root, updater = 'V403', update_time = CURRENT_TIMESTAMP
            WHERE tenant_id = rec.tenant_id AND category_type_code = 'emergency_contact' AND deleted = false
              AND top_level_category_id IS NULL;
        END IF;

        EXECUTE format($q$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, parent_id, sort, status,
                custom_fields, creator, updater, deleted,
                organization_id, department_id, person_id, post_role, mobile
            )
            SELECT u.tenant_id, 'emergency_contact', %s, u.name,
                   'ec-person-' || u.id::text, 0, u.id::int, 1,
                   '{}'::jsonb, 'V403', 'V403', false,
                   d.organization_id, u.department_id, u.id, roles.post_role, u.mobile
            FROM dynamicbusiness.%I u
            JOIN dynamicbusiness.%I d ON d.id = u.department_id AND d.deleted = false AND d.tenant_id = u.tenant_id
            LEFT JOIN (
                SELECT DISTINCT ON (mobile) mobile, post_role
                FROM (VALUES
                    ('13241736682','A角'),
                    ('13701193186','B角'),
                    ('15030615136','A角'),
                    ('15128667973','B角'),
                    ('13552683670','A角'),
                    ('15133680019','B角'),
                    ('18033680333','A角'),
                    ('18500362202','B角'),
                    ('13633164905','A角'),
                    ('13930646645','B角'),
                    ('18031636010','A角'),
                    ('18910968100','B角'),
                    ('13831695593','A角'),
                    ('18627025508','B角'),
                    ('15100665921','A角'),
                    ('13810209276','B角'),
                    ('13701052915','A角'),
                    ('15832623241','B角'),
                    ('18931656116','A角'),
                    ('17766700888','B角'),
                    ('13653363111','A角'),
                    ('18903167678','B角'),
                    ('13930601972','A角'),
                    ('15831669029','B角'),
                    ('13932628336','A角'),
                    ('13721770207','B角'),
                    ('18631692767','A角'),
                    ('15303367636','B角'),
                    ('18931650655','A角'),
                    ('18034060250','B角'),
                    ('13813813135','A角'),
                    ('13952840115','B角'),
                    ('15801398664','A角'),
                    ('18611172711','B角'),
                    ('15081680786','A角'),
                    ('17805004560','B角'),
                    ('15019276408','A角'),
                    ('13599042439','B角'),
                    ('13510341880','A角'),
                    ('18665806255','B角'),
                    ('18959108886','A角'),
                    ('15666451106','B角'),
                    ('18510863688','A角'),
                    ('13799667175','B角'),
                    ('13911572078','A角'),
                    ('18931688278','B角'),
                    ('13358993055','A角'),
                    ('13571866230','B角'),
                    ('18545234333','A角'),
                    ('13780262816','B角'),
                    ('18702088099','A角'),
                    ('18244242976','B角')
                ) AS role_row(mobile, post_role)
            ) roles ON roles.mobile = u.mobile
            WHERE u.deleted = false AND u.tenant_id = %s
              AND (
                  u.creator = 'plan-contact'
                  OR u.mobile = '18627025508'
                  OR (u.name, u.mobile) IN (
                      ('冯庆善','18031636226'),
                      ('沈琛','13911375688'),
                      ('闫宝东','13910621581'),
                      ('闫彦','15801379227'),
                      ('丁建林','13701256622'),
                      ('赵忠勋','13501362201'),
                      ('李建康','13911378500'),
                      ('李荡','13901133226')
                  )
              )
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = u.tenant_id
                    AND own.code = 'ec-person-' || u.id::text
              )
        $q$, v_table, v_model_pk, v_user_table, v_dept_table, rec.tenant_id, v_table);

        EXECUTE format($q$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, parent_id, sort, status,
                custom_fields, creator, updater, deleted,
                organization_id, department_id, landline
            )
            SELECT d.tenant_id, 'emergency_contact', %s, d.name,
                   'ec-duty-dept-' || d.id::text, 0, d.id::int, 1,
                   '{}'::jsonb, 'V403', 'V403', false,
                   d.organization_id, d.id,
                   CASE d.name
                       WHEN '集团应急值班室' THEN '010-87981234'
                       WHEN '生产部应急中心' THEN '010-87981900'
                   END
            FROM dynamicbusiness.%I d
            WHERE d.deleted = false AND d.tenant_id = %s
              AND d.name IN ('集团应急值班室', '生产部应急中心')
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = d.tenant_id
                    AND own.code = 'ec-duty-dept-' || d.id::text
              )
        $q$, v_table, v_model_pk, v_dept_table, rec.tenant_id, v_table);

        EXECUTE format($q$
            INSERT INTO dynamicbusiness.%I (
                tenant_id, entity_type_code, model_id, name, code, parent_id, sort, status,
                custom_fields, creator, updater, deleted,
                organization_id, landline
            )
            SELECT o.tenant_id, 'emergency_contact', %s, phone_row.phone_name,
                   'ec-duty-org-' || o.id::text || '-' || phone_row.phone_sort::text,
                   0, phone_row.phone_sort, 1,
                   '{}'::jsonb, 'V403', 'V403', false,
                   o.id, phone_row.landline
            FROM dynamicbusiness.%I o
            CROSS JOIN (VALUES
                ('应急值班室', '0316-5973791', 1),
                ('专项应急领导小组办公室', '0316-5973767', 2)
            ) AS phone_row(phone_name, landline, phone_sort)
            WHERE o.deleted = false AND o.tenant_id = %s
              AND o.name = '国家管网集团建设项目管理分公司'
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = o.tenant_id
                    AND own.code = 'ec-duty-org-' || o.id::text || '-' || phone_row.phone_sort::text
              )
        $q$, v_table, v_model_pk, v_org_table, rec.tenant_id, v_table);

        EXECUTE format($q$
            INSERT INTO dynamicbusiness.%I (
                entity_id, category_id, entity_type_code, sort,
                creator, updater, deleted, tenant_id
            )
            SELECT e.id,
                   COALESCE(dept_cat.id, org_cat.id),
                   'emergency_contact', 0,
                   'V403', 'V403', false, e.tenant_id
            FROM dynamicbusiness.%I e
            LEFT JOIN dynamicbusiness.dynamic_category dept_cat
              ON dept_cat.deleted = false AND dept_cat.tenant_id = e.tenant_id
             AND dept_cat.category_type_code = 'emergency_contact'
             AND e.department_id IS NOT NULL
             AND dept_cat.code = 'ec-dept-' || e.department_id::text
            LEFT JOIN dynamicbusiness.dynamic_category org_cat
              ON org_cat.deleted = false AND org_cat.tenant_id = e.tenant_id
             AND org_cat.category_type_code = 'emergency_contact'
             AND org_cat.code = 'ec-org-' || e.organization_id::text
            WHERE e.deleted = false AND e.tenant_id = %s AND e.creator = 'V403'
              AND COALESCE(dept_cat.id, org_cat.id) IS NOT NULL
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = e.tenant_id
                    AND own.entity_type_code = 'emergency_contact'
                    AND own.entity_id = e.id
                    AND own.category_id = COALESCE(dept_cat.id, org_cat.id)
              )
        $q$, v_rel_table, v_table, rec.tenant_id, v_rel_table);

        -- 部门名称和组织名称相同的，人直接挂在这个组织上，不再多一层同名部门。
        EXECUTE format($q$
            UPDATE dynamicbusiness.%I link
            SET category_id = parent.id, updater = 'V403', update_time = CURRENT_TIMESTAMP
            FROM dynamicbusiness.dynamic_category dept
            JOIN dynamicbusiness.dynamic_category parent
              ON parent.id = dept.parent_id AND parent.deleted = false
            WHERE link.deleted = false AND link.tenant_id = %s
              AND link.entity_type_code = 'emergency_contact'
              AND link.category_id = dept.id
              AND dept.deleted = false
              AND dept.tenant_id = %s
              AND dept.category_type_code = 'emergency_contact'
              AND dept.code LIKE 'ec-dept-%%'
              AND dept.name = parent.name
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = link.tenant_id
                    AND own.entity_type_code = 'emergency_contact'
                    AND own.entity_id = link.entity_id
                    AND own.category_id = parent.id
              )
        $q$, v_rel_table, rec.tenant_id, rec.tenant_id, v_rel_table);

        EXECUTE format($q$
            UPDATE dynamicbusiness.%I link
            SET deleted = true, updater = 'V403', update_time = CURRENT_TIMESTAMP
            FROM dynamicbusiness.dynamic_category dept
            JOIN dynamicbusiness.dynamic_category parent ON parent.id = dept.parent_id
            WHERE link.deleted = false AND link.tenant_id = %s
              AND link.entity_type_code = 'emergency_contact'
              AND link.category_id = dept.id
              AND dept.tenant_id = %s
              AND dept.category_type_code = 'emergency_contact'
              AND dept.code LIKE 'ec-dept-%%'
              AND dept.name = parent.name
        $q$, v_rel_table, rec.tenant_id, rec.tenant_id);

        UPDATE dynamicbusiness.dynamic_category dept
        SET deleted = true, updater = 'V403', update_time = CURRENT_TIMESTAMP
        FROM dynamicbusiness.dynamic_category parent
        WHERE dept.parent_id = parent.id
          AND dept.deleted = false
          AND dept.tenant_id = rec.tenant_id
          AND dept.category_type_code = 'emergency_contact'
          AND dept.code LIKE 'ec-dept-%'
          AND dept.name = parent.name;

        EXECUTE format($q$
            INSERT INTO dynamicbusiness.%I (
                model_id, category_id, entity_type_code, sort, creator, updater, deleted, tenant_id,
                model_code, category_code
            )
            SELECT %s, c.id, 'emergency_contact', 1, 'V403', 'V403', false, c.tenant_id,
                   'MODEL-emergency-contact', c.code
            FROM dynamicbusiness.dynamic_category c
            WHERE c.deleted = false AND c.tenant_id = %s
              AND c.category_type_code = 'emergency_contact'
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.%I own
                  WHERE own.deleted = false AND own.tenant_id = c.tenant_id
                    AND own.entity_type_code = 'emergency_contact'
                    AND own.model_id = %s AND own.category_id = c.id
              )
        $q$, v_model_rel, v_model_pk, rec.tenant_id, v_model_rel, v_model_pk);

        SELECT data_layout_id, model_layout_id INTO v_src_data, v_src_model
        FROM dynamicbusiness.dynamic_entity_type
        WHERE tenant_id = rec.tenant_id AND code = 'emergency_resource' AND deleted = false
        ORDER BY id LIMIT 1;

        PERFORM setval('dynamicbusiness.dm_entity_dimension_id_seq',
            GREATEST((SELECT MAX(id) FROM dynamicbusiness.dm_data_tab_layout), 1));
        PERFORM setval('dynamicbusiness.dm_data_tab_column_relation_id_seq',
            GREATEST((SELECT MAX(id) FROM dynamicbusiness.dm_data_tab_column_relation), 1));

        IF v_src_data IS NOT NULL AND v_src_model IS NOT NULL AND EXISTS (
            SELECT 1 FROM dynamicbusiness.dynamic_entity_type
            WHERE tenant_id = rec.tenant_id AND code = 'emergency_contact' AND deleted = false
              AND data_layout_id IS NULL
        ) THEN
            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '数据页签·紧急通讯录', false, source_template_id, 'V403', 'V403', false, rec.tenant_id, settings_json
            FROM dynamicbusiness.dm_workbench_layout
            WHERE id = v_src_data
            RETURNING id INTO v_data;

            INSERT INTO dynamicbusiness.dm_workbench_layout (
                name, is_template, source_template_id, creator, updater, deleted, tenant_id, settings_json)
            SELECT '模型管理·紧急通讯录', false, source_template_id, 'V403', 'V403', false, rec.tenant_id, settings_json
            FROM dynamicbusiness.dm_workbench_layout
            WHERE id = v_src_model
            RETURNING id INTO v_model_layout;

            FOR v_row IN
                SELECT * FROM dynamicbusiness.dm_data_tab_layout
                WHERE layout_id IN (v_src_data, v_src_model) AND deleted = false
                ORDER BY id
            LOOP
                v_props := NULL;
                IF v_row.props_id IS NOT NULL THEN
                    INSERT INTO platformresource.pr_component_props (
                        is_template, component_id, component_code, data_source, template_id,
                        schema_version, props, props_override, name, status, sort, description,
                        creator, updater, deleted, tenant_id)
                    SELECT is_template, component_id, component_code, data_source, template_id,
                           schema_version, props, props_override, name, status, sort, description,
                           'V403', 'V403', false, rec.tenant_id
                    FROM platformresource.pr_component_props
                    WHERE id = v_row.props_id
                    RETURNING id INTO v_props;
                END IF;
                INSERT INTO dynamicbusiness.dm_data_tab_layout (
                    tenant_id, entity_type_code, column_kind, tab_id, props_id, enabled,
                    column_meta, creator, updater, deleted, layout_id)
                VALUES (
                    rec.tenant_id, 'emergency_contact', v_row.column_kind, v_row.tab_id, v_props, v_row.enabled,
                    replace(replace(coalesce(v_row.column_meta::text, '{}'), 'emergency_resource', 'emergency_contact'),
                            '应急资源', '紧急通讯录')::jsonb,
                    'V403', 'V403', false,
                    CASE WHEN v_row.layout_id = v_src_data THEN v_data ELSE v_model_layout END);
            END LOOP;

            FOR v_rel IN
                SELECT * FROM dynamicbusiness.dm_data_tab_column_relation
                WHERE layout_id IN (v_src_data, v_src_model) AND deleted = false
            LOOP
                INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
                    entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
                    from_type_code, to_type_code, relation_meta, creator, updater, deleted, tenant_id, layout_id)
                VALUES (
                    'emergency_contact', v_rel.edge_id, v_rel.from_column_identity, v_rel.to_column_identity,
                    v_rel.relation_kind, 'emergency_contact', 'emergency_contact',
                    v_rel.relation_meta, 'V403', 'V403', false, rec.tenant_id,
                    CASE WHEN v_rel.layout_id = v_src_data THEN v_data ELSE v_model_layout END);
            END LOOP;

            UPDATE dynamicbusiness.dynamic_entity_type
            SET data_layout_id = v_data,
                model_layout_id = v_model_layout,
                updater = 'V403',
                update_time = CURRENT_TIMESTAMP
            WHERE tenant_id = rec.tenant_id AND code = 'emergency_contact' AND deleted = false;
        END IF;

        DROP TABLE IF EXISTS ec_org;
    END LOOP;
END $$;

UPDATE tenant_capability_pack
SET opened_page_codes = opened_page_codes || ',emergency-contact',
    updater = '1',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND pack_code = 'emergency'
  AND opened_page_codes IS NOT NULL
  AND opened_page_codes <> ''
  AND position('emergency-contact' IN opened_page_codes) = 0;

INSERT INTO tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT p.tenant_id, p.id, '紧急通讯录', 'emergency-contact',
       COALESCE((SELECT MAX(c.sort) + 1 FROM tenant_portal_menu c
                 WHERE c.deleted = false AND c.parent_id = p.id), 0),
       '1', '1', false
FROM tenant_portal_menu p
WHERE p.deleted = false
  AND p.title = '应急'
  AND (p.page_code IS NULL OR p.page_code = '')
  AND NOT EXISTS (
      SELECT 1 FROM tenant_portal_menu x
      WHERE x.deleted = false AND x.tenant_id = p.tenant_id AND x.page_code = 'emergency-contact'
  );

INSERT INTO dynamic_page_role_grant (
    role_id, page_code, action, creator, updater, tenant_id
)
SELECT DISTINCT g.role_id, 'emergency-contact', g.action, '1', '1', g.tenant_id
FROM dynamic_page_role_grant g
WHERE g.deleted = false
  AND g.page_code = 'emergency-plan'
  AND g.action IN ('view', 'maintain')
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_page_role_grant x
      WHERE x.deleted = false AND x.role_id = g.role_id
        AND x.page_code = 'emergency-contact' AND x.action = g.action
        AND x.tenant_id = g.tenant_id
  );

INSERT INTO dynamic_catalog_role_grant (
    role_id, registry_code, operation, creator, updater, deleted, tenant_id, subject
)
SELECT g.role_id, 'emergency_contact', g.operation, 'V403', 'V403', false, g.tenant_id, g.subject
FROM dynamic_catalog_role_grant g
WHERE g.deleted = false
  AND g.registry_code = 'emergency_expert'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_catalog_role_grant x
      WHERE x.deleted = false AND x.role_id = g.role_id
        AND x.registry_code = 'emergency_contact' AND x.operation = g.operation
        AND x.subject = g.subject AND x.tenant_id = g.tenant_id
  );
