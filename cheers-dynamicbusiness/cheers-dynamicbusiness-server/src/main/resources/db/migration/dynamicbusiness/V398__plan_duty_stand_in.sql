-- 预案职务上还只有一个人的，再补一个 B 角。
-- 先分配的人是 A 角。这里补的人是 B 角，挂同一个职务，部门跟这个职务所在部门。
-- 姓名用人名，和本公司已有的人不重名。不改 A 角，不改预案。
SET search_path TO dynamicbusiness;

DO $$
DECLARE
    rec record;
    surnames text[] := ARRAY[
        '赵','钱','孙','李','周','吴','郑','王','冯','陈','褚','卫',
        '蒋','沈','韩','杨','朱','秦','尤','许','何','吕','施','张',
        '孔','曹','严','华','金','魏','陶','姜','戚','谢','邹','喻'
    ];
    givens text[] := ARRAY[
        '文博','海涛','晓明','建国','志强','嘉树','思远','子轩','浩然','明哲',
        '承志','景行','书恒','安国','德成','启明'
    ];
    picked text;
    shift int;
    surname_at int;
    given_at int;
    new_id bigint;
    made int := 0;
BEGIN
    FOR rec IN
        SELECT
            duty.id AS duty_key,
            company.id AS org_key,
            COALESCE(
                dept.id,
                (
                    SELECT holder.department_id
                    FROM dynamicbusiness.dynamic_duty_post_user AS assigned
                    JOIN dynamicbusiness.ent_user_account_t1 AS holder
                      ON holder.id = assigned.user_id AND holder.deleted = false
                    WHERE assigned.deleted = false
                      AND assigned.tenant_id = 1
                      AND assigned.duty_post_id = duty.id
                    LIMIT 1
                )
            ) AS dept_key
        FROM dynamicbusiness.ent_duty_post_t1 AS duty
        JOIN (
            SELECT DISTINCT seat.seat ->> 'postName' AS post_name
            FROM dynamicbusiness.ent_emergentcy_plan_t1 AS plan
            CROSS JOIN LATERAL jsonb_array_elements(plan.custom_fields -> 'command_org_template' -> 'levels') AS lvl(level)
            CROSS JOIN LATERAL jsonb_array_elements(lvl.level -> 'groups') AS g(grp)
            CROSS JOIN LATERAL jsonb_array_elements(COALESCE(g.grp -> 'seats', '[]'::jsonb)) AS seat(seat)
            WHERE plan.deleted = false
              AND plan.name = '生产安全事故综合应急预案'
              AND COALESCE(seat.seat ->> 'postName', '') <> ''
        ) AS seats ON seats.post_name = duty.name
        LEFT JOIN dynamicbusiness.ent_department_t1 AS dept
          ON duty.custom_fields ->> 'managementUnitRegistry' = 'department'
         AND dept.deleted = false
         AND dept.id = (duty.custom_fields ->> 'managementUnitId')::bigint
        LEFT JOIN dynamicbusiness.ent_organization_t1 AS company_of_dept
          ON company_of_dept.id = dept.organization_id
         AND company_of_dept.deleted = false
        LEFT JOIN dynamicbusiness.ent_organization_t1 AS company_direct
          ON duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
         AND company_direct.deleted = false
         AND company_direct.id = (duty.custom_fields ->> 'managementUnitId')::bigint
        JOIN dynamicbusiness.ent_organization_t1 AS company
          ON company.id = COALESCE(company_of_dept.id, company_direct.id)
         AND company.deleted = false
         AND company.model_id IN (2970, 2971, 2972)
        WHERE duty.deleted = false
          AND (
              SELECT count(*)
              FROM dynamicbusiness.dynamic_duty_post_user AS assigned
              WHERE assigned.deleted = false
                AND assigned.tenant_id = 1
                AND assigned.duty_post_id = duty.id
          ) = 1
          AND NOT EXISTS (
              SELECT 1
              FROM dynamicbusiness.ent_user_account_t1 AS existing
              WHERE existing.deleted = false
                AND existing.code = 'plan-holder-b-' || duty.id
          )
        ORDER BY duty.id
    LOOP
        IF rec.dept_key IS NULL THEN
            RAISE EXCEPTION '职务 % 没有部门，补不出 B 角', rec.duty_key;
        END IF;
        picked := NULL;
        surname_at := 1 + ((rec.duty_key * 7 + rec.org_key) % 36);
        FOR shift IN 0..15 LOOP
            given_at := 1 + ((rec.duty_key * 11 + rec.org_key + shift) % 16);
            picked := surnames[surname_at] || givens[given_at];
            EXIT WHEN NOT EXISTS (
                SELECT 1
                FROM dynamicbusiness.ent_user_account_t1 AS person
                JOIN dynamicbusiness.ent_department_t1 AS person_dept
                  ON person_dept.id = person.department_id
                WHERE person.deleted = false
                  AND person_dept.organization_id = rec.org_key
                  AND person.name = picked
            );
            picked := NULL;
        END LOOP;
        IF picked IS NULL THEN
            RAISE EXCEPTION '公司 % 的职务 % 补不出不重名的 B 角', rec.org_key, rec.duty_key;
        END IF;
        INSERT INTO dynamicbusiness.ent_user_account_t1 (
            tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
            custom_fields, mobile, department_id, creator, deleted
        ) VALUES (
            1, 'user_account', 2580, picked, 'plan-holder-b-' || rec.duty_key,
            1, 0, 0, '{}'::jsonb, '138' || lpad(rec.duty_key::text, 8, '0'),
            rec.dept_key, 'V398', false
        )
        RETURNING id INTO new_id;
        INSERT INTO dynamicbusiness.dynamic_duty_post_user (
            duty_post_id, user_id, tenant_id, creator, deleted
        ) VALUES (
            rec.duty_key, new_id, 1, 'V398', false
        );
        made := made + 1;
    END LOOP;
    RAISE NOTICE 'B角 % 人', made;
END $$;
