-- 预案职务里点名的部门，公司上还没有的先补上。
-- 这些职务原来挂在公司上的，改挂到对应部门。公司领导职务仍挂在公司上。
-- 已经建的人员改用人名，所属部门改成职务所在的部门。领导没有部门，不再放进办公室。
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
    'plan-dept-' || company.id || '-' || spec.slot,
    1,
    0,
    company.id,
    '{}'::jsonb,
    'V395',
    false
FROM (
    SELECT DISTINCT (duty.custom_fields ->> 'managementUnitId')::bigint AS id
    FROM dynamicbusiness.ent_duty_post_t1 AS duty
    WHERE duty.deleted = false
      AND duty.creator IN ('V392', 'V393')
      AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
) AS company
CROSS JOIN (
    VALUES
        ('lng', 'LNG工程部'),
        ('engineering', '工程技术部'),
        ('procurement', '物资采办部'),
        ('pr', '公共关系部'),
        ('cost', '工程造价管理中心'),
        ('pipeline', '管道部'),
        ('hse', '质量安全环保部')
) AS spec(slot, dept_name)
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.ent_department_t1 AS existing
    WHERE existing.deleted = false
      AND existing.organization_id = company.id
      AND existing.name = spec.dept_name
);

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET custom_fields = jsonb_build_object(
        'managementUnitRegistry', 'department',
        'managementUnitId', dept.id
    ),
    updater = 'V395',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_department_t1 AS dept
WHERE duty.deleted = false
  AND duty.creator IN ('V392', 'V393')
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'organization'
  AND dept.deleted = false
  AND dept.organization_id = (duty.custom_fields ->> 'managementUnitId')::bigint
  AND dept.name = CASE duty.name
      WHEN 'LNG工程部经理' THEN 'LNG工程部'
      WHEN '工程技术部经理' THEN '工程技术部'
      WHEN '物资采办部经理' THEN '物资采办部'
      WHEN '公共关系部经理' THEN '公共关系部'
      WHEN '工程造价管理中心经理' THEN '工程造价管理中心'
      WHEN '管道工程部经理' THEN '管道部'
      WHEN '质量安全环保部经理' THEN '质量安全环保部'
  END;

WITH placed AS (
    SELECT
        person.id,
        duty.custom_fields,
        COALESCE(dept.organization_id, (duty.custom_fields ->> 'managementUnitId')::bigint) AS company_id
    FROM dynamicbusiness.ent_user_account_t1 AS person
    JOIN dynamicbusiness.ent_duty_post_t1 AS duty
      ON duty.deleted = false
     AND duty.id = substring(person.code FROM 'plan-holder-(.*)')::bigint
    LEFT JOIN dynamicbusiness.ent_department_t1 AS dept
      ON duty.custom_fields ->> 'managementUnitRegistry' = 'department'
     AND dept.deleted = false
     AND dept.id = (duty.custom_fields ->> 'managementUnitId')::bigint
    WHERE person.deleted = false
      AND person.creator = 'V394'
),
named AS (
    SELECT
        placed.id,
        (ARRAY[
            '赵','钱','孙','李','周','吴','郑','王','冯','陈','褚','卫',
            '蒋','沈','韩','杨','朱','秦','尤','许','何','吕','施','张',
            '孔','曹','严','华','金','魏','陶','姜','戚','谢','邹','喻'
        ])[1 + ((row_number() OVER (PARTITION BY placed.company_id ORDER BY placed.id) + placed.company_id) % 36)]
        || (ARRAY[
            '文博','海涛','晓明','建国','志强','嘉树','思远','子轩','浩然','明哲',
            '承志','景行','书恒','安国','德成','启明'
        ])[1 + ((row_number() OVER (PARTITION BY placed.company_id ORDER BY placed.id) * 3 + placed.company_id) % 16)] AS person_name,
        CASE
            WHEN placed.custom_fields ->> 'managementUnitRegistry' = 'department'
                THEN (placed.custom_fields ->> 'managementUnitId')::bigint
        END AS department_id
    FROM placed
)
UPDATE dynamicbusiness.ent_user_account_t1 AS person
SET name = named.person_name,
    department_id = named.department_id,
    updater = 'V395',
    update_time = CURRENT_TIMESTAMP
FROM named
WHERE person.id = named.id;
