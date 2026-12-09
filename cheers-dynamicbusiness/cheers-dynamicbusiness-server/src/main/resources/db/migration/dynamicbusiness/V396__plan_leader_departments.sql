-- 公司领导这六个职务原来挂在公司上，人员没有部门，组织里的人员名单和会议名单都看不到部门。
-- 党委书记、党委副书记：集团补党组，省公司和分公司补党委，职务改挂到这个部门。
-- 纪委书记挂到已有的纪委办公室，没有就挂综合监督部。总会计师挂到已有的财务部。
-- 总经理、副总经理没有职能部门，补公司领导，两人挂在这个部门。人员的所属部门改成职务所在的部门。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.ent_department_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id,
    organization_id, custom_fields, creator, deleted
)
SELECT
    1,
    'department',
    2579,
    spec.dept_name,
    'plan-dept-' || spec.company_id || '-party',
    1,
    0,
    spec.company_id,
    '{}'::jsonb,
    'V396',
    false
FROM (
    SELECT
        company.id AS company_id,
        CASE WHEN EXISTS (
            SELECT 1
            FROM dynamicbusiness.ent_department_t1 AS named
            WHERE named.deleted = false
              AND named.organization_id = company.id
              AND named.name LIKE '%党组%'
        ) THEN '党组' ELSE '党委' END AS dept_name
    FROM (
        SELECT DISTINCT (duty.custom_fields ->> 'managementUnitId')::bigint AS id
        FROM dynamicbusiness.ent_duty_post_t1 AS duty
        WHERE duty.deleted = false
          AND duty.creator = 'V392'
          AND duty.name = '党委书记'
          AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
    ) AS company
) AS spec
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.ent_department_t1 AS existing
    WHERE existing.deleted = false
      AND existing.organization_id = spec.company_id
      AND existing.name = spec.dept_name
);

INSERT INTO dynamicbusiness.ent_department_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id,
    organization_id, custom_fields, creator, deleted
)
SELECT
    1,
    'department',
    2579,
    '公司领导',
    'plan-dept-' || company.id || '-leadership',
    1,
    0,
    company.id,
    '{}'::jsonb,
    'V396',
    false
FROM (
    SELECT DISTINCT (duty.custom_fields ->> 'managementUnitId')::bigint AS id
    FROM dynamicbusiness.ent_duty_post_t1 AS duty
    WHERE duty.deleted = false
      AND duty.creator = 'V392'
      AND duty.name = '总经理'
      AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
) AS company
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.ent_department_t1 AS existing
    WHERE existing.deleted = false
      AND existing.organization_id = company.id
      AND existing.name = '公司领导'
);

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET custom_fields = jsonb_build_object(
        'managementUnitRegistry', 'department',
        'managementUnitId', dept.id
    ),
    updater = 'V396',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_department_t1 AS dept
WHERE duty.deleted = false
  AND duty.creator = 'V392'
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
  AND duty.name IN ('党委书记', '党委副书记')
  AND dept.deleted = false
  AND dept.organization_id = (duty.custom_fields ->> 'managementUnitId')::bigint
  AND dept.name = CASE
      WHEN EXISTS (
          SELECT 1
          FROM dynamicbusiness.ent_department_t1 AS named
          WHERE named.deleted = false
            AND named.organization_id = dept.organization_id
            AND named.name LIKE '%党组%'
            AND named.name <> '党组'
      ) THEN '党组'
      ELSE '党委'
  END;

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET custom_fields = jsonb_build_object(
        'managementUnitRegistry', 'department',
        'managementUnitId', dept.id
    ),
    updater = 'V396',
    update_time = CURRENT_TIMESTAMP
FROM (
    SELECT DISTINCT ON (organization_id) id, organization_id
    FROM dynamicbusiness.ent_department_t1
    WHERE deleted = false
      AND name IN ('纪委办公室', '综合监督部')
    ORDER BY organization_id, CASE name WHEN '纪委办公室' THEN 0 ELSE 1 END, id
) AS dept
WHERE duty.deleted = false
  AND duty.creator = 'V392'
  AND duty.name = '纪委书记'
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
  AND dept.organization_id = (duty.custom_fields ->> 'managementUnitId')::bigint;

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET custom_fields = jsonb_build_object(
        'managementUnitRegistry', 'department',
        'managementUnitId', dept.id
    ),
    updater = 'V396',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_department_t1 AS dept
WHERE duty.deleted = false
  AND duty.creator = 'V392'
  AND duty.name = '总会计师'
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
  AND dept.deleted = false
  AND dept.name = '财务部'
  AND dept.organization_id = (duty.custom_fields ->> 'managementUnitId')::bigint;

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET custom_fields = jsonb_build_object(
        'managementUnitRegistry', 'department',
        'managementUnitId', dept.id
    ),
    updater = 'V396',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_department_t1 AS dept
WHERE duty.deleted = false
  AND duty.creator = 'V392'
  AND duty.name IN ('总经理', '副总经理')
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
  AND dept.deleted = false
  AND dept.name = '公司领导'
  AND dept.organization_id = (duty.custom_fields ->> 'managementUnitId')::bigint;

UPDATE dynamicbusiness.ent_user_account_t1 AS person
SET department_id = (duty.custom_fields ->> 'managementUnitId')::bigint,
    updater = 'V396',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_duty_post_t1 AS duty
WHERE person.deleted = false
  AND person.creator = 'V394'
  AND duty.deleted = false
  AND duty.updater = 'V396'
  AND duty.id = substring(person.code FROM 'plan-holder-(.*)')::bigint
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department';
