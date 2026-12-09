-- 给预案补上的公司应急领导小组职务各建一个人，并记下他担任这条职务。
-- 人写在用户目录。职务分配只写「这个人担任这个职务」，不写任职，也不写登录口令。
-- 挂在部门上的人，所属部门就是这个部门。挂在公司上的人，所属部门用这家公司的办公室。
-- 已经建过的人不再建。已经担任的不再分配。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.ent_user_account_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, mobile, department_id, creator, deleted
)
SELECT
    1,
    'user_account',
    2580,
    holder.org_name || holder.post_name,
    'plan-holder-' || holder.duty_id,
    1,
    0,
    0,
    '{}'::jsonb,
    '137' || lpad(holder.duty_id::text, 8, '0'),
    holder.department_id,
    'V394',
    false
FROM (
    SELECT
        duty.id AS duty_id,
        duty.name AS post_name,
        COALESCE(host_org.name, dept_org.name, '') AS org_name,
        CASE
            WHEN duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                THEN (duty.custom_fields ->> 'managementUnitId')::bigint
            ELSE office.id
        END AS department_id
    FROM dynamicbusiness.ent_duty_post_t1 AS duty
    LEFT JOIN dynamicbusiness.ent_organization_t1 AS host_org
        ON duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
       AND host_org.deleted = false
       AND host_org.id = (duty.custom_fields ->> 'managementUnitId')::bigint
    LEFT JOIN dynamicbusiness.ent_department_t1 AS host_dept
        ON duty.custom_fields ->> 'managementUnitRegistry' = 'department'
       AND host_dept.deleted = false
       AND host_dept.id = (duty.custom_fields ->> 'managementUnitId')::bigint
    LEFT JOIN dynamicbusiness.ent_organization_t1 AS dept_org
        ON dept_org.id = host_dept.organization_id
       AND dept_org.deleted = false
    LEFT JOIN LATERAL (
        SELECT department.id
        FROM dynamicbusiness.ent_department_t1 AS department
        WHERE department.deleted = false
          AND department.organization_id = host_org.id
          AND department.name IN (
              '办公室（党委办公室）',
              '集团办公室（党组办公室、董事会办公室）'
          )
        ORDER BY CASE department.name
            WHEN '办公室（党委办公室）' THEN 0
            ELSE 1
        END
        LIMIT 1
    ) AS office ON duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
    WHERE duty.deleted = false
      AND duty.creator IN ('V392', 'V393')
) AS holder
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.ent_user_account_t1 AS existing
    WHERE existing.deleted = false
      AND existing.code = 'plan-holder-' || holder.duty_id
);

INSERT INTO dynamicbusiness.dynamic_duty_post_user (
    duty_post_id, user_id, tenant_id, creator, deleted
)
SELECT
    substring(person.code FROM 'plan-holder-(.*)')::bigint,
    person.id,
    1,
    'V394',
    false
FROM dynamicbusiness.ent_user_account_t1 AS person
WHERE person.deleted = false
  AND person.creator = 'V394'
  AND person.code LIKE 'plan-holder-%'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_duty_post_user AS held
      WHERE held.deleted = false
        AND held.tenant_id = 1
        AND held.user_id = person.id
        AND held.duty_post_id = substring(person.code FROM 'plan-holder-(.*)')::bigint
  );
