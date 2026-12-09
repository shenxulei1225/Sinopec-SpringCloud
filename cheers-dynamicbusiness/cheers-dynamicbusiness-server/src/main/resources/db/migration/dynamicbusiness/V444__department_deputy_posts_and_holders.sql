-- 有经理、还没有副职的部门，补一条副职。办公室用副主任，其余用「部门名 + 副职」。
-- 已经有副职的部门不另建。公司领导的副总经理、党委的副书记不算缺副职。
-- 挂在部门上、还没有任职人的副职和副主任，各配一位任职人。人不兼其他职务。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.ent_duty_post_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, creator, deleted
)
SELECT
    1,
    'duty_post',
    2583,
    CASE
        WHEN dept.name = '办公室（党委办公室）' THEN '办公室副主任'
        WHEN dept.name = '纪委办公室' THEN '纪委办公室副主任'
        WHEN dept.name LIKE '%（%' THEN split_part(dept.name, '（', 1) || '副职'
        ELSE dept.name || '副职'
    END,
    'duty-department-' || dept.id || '-dept-deputy',
    1,
    0,
    2,
    jsonb_build_object(
        'managementUnitRegistry', 'department',
        'managementUnitId', dept.id
    ),
    'V444',
    false
FROM dynamicbusiness.ent_department_t1 AS dept
WHERE dept.deleted = false
  AND EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_duty_post_t1 AS manager
      WHERE manager.deleted = false
        AND manager.custom_fields ->> 'managementUnitRegistry' = 'department'
        AND manager.custom_fields ->> 'managementUnitId' = dept.id::text
        AND manager.name LIKE '%经理'
        AND manager.name NOT LIKE '%副%'
  )
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_duty_post_t1 AS deputy
      WHERE deputy.deleted = false
        AND deputy.custom_fields ->> 'managementUnitRegistry' = 'department'
        AND deputy.custom_fields ->> 'managementUnitId' = dept.id::text
        AND deputy.name LIKE '%副%'
  )
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_duty_post_t1 AS existing
      WHERE existing.deleted = false
        AND existing.code = 'duty-department-' || dept.id || '-dept-deputy'
  );

INSERT INTO dynamicbusiness.ent_user_account_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, mobile, department_id, creator, deleted
)
SELECT
    1,
    'user_account',
    2580,
    (ARRAY[
        '赵','钱','孙','李','周','吴','郑','王','冯','陈','褚','卫',
        '蒋','沈','韩','杨','朱','秦','尤','许','何','吕','施','张',
        '孔','曹','严','华','金','魏','陶','姜','戚','谢','邹','喻'
    ])[1 + ((row_number() OVER (ORDER BY duty.id) + 11) % 36)]
    || (ARRAY[
        '文博','海涛','晓明','建国','志强','嘉树','思远','子轩','浩然','明哲',
        '承志','景行','书恒','安国','德成','启明'
    ])[1 + ((row_number() OVER (ORDER BY duty.id) * 7 + 3) % 16)],
    'deputy-holder-' || duty.id,
    1,
    0,
    0,
    '{}'::jsonb,
    '138' || lpad(duty.id::text, 8, '0'),
    (duty.custom_fields ->> 'managementUnitId')::bigint,
    'V444',
    false
FROM dynamicbusiness.ent_duty_post_t1 AS duty
WHERE duty.deleted = false
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
  AND (duty.name LIKE '%副职' OR duty.name LIKE '%副主任')
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_duty_post_user AS held
      WHERE held.deleted = false
        AND held.duty_post_id = duty.id
  )
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_user_account_t1 AS existing
      WHERE existing.deleted = false
        AND existing.code = 'deputy-holder-' || duty.id
  );

INSERT INTO dynamicbusiness.dynamic_duty_post_user (
    duty_post_id, user_id, tenant_id, creator, deleted
)
SELECT
    substring(person.code FROM 'deputy-holder-(.*)')::bigint,
    person.id,
    1,
    'V444',
    false
FROM dynamicbusiness.ent_user_account_t1 AS person
WHERE person.deleted = false
  AND person.creator = 'V444'
  AND person.code LIKE 'deputy-holder-%'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_duty_post_user AS held
      WHERE held.deleted = false
        AND held.tenant_id = 1
        AND held.user_id = person.id
        AND held.duty_post_id = substring(person.code FROM 'deputy-holder-(.*)')::bigint
  );
