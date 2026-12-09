-- 副职改成副经理。名称跟着这个部门已经有的经理走，例如管道工程部经理对应管道工程部副经理。
-- 部门上已经有经理时，另建的「负责人」去掉。还没有经理时，「负责人」改成经理。
-- 主任、副主任、副书记、副总经理不改。任职人还在原职务上。被去掉的「负责人」只解除任职，人不删。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.dynamic_duty_post_user AS assigned
SET deleted = true,
    updater = 'V445',
    update_time = CURRENT_TIMESTAMP
WHERE assigned.deleted = false
  AND assigned.duty_post_id IN (
      SELECT duty.id
      FROM dynamicbusiness.ent_duty_post_t1 AS duty
      JOIN dynamicbusiness.ent_department_t1 AS dept
        ON dept.deleted = false
       AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
       AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
      WHERE duty.deleted = false
        AND (
            duty.name = dept.name || '负责人'
            OR duty.name = split_part(dept.name, '（', 1) || '负责人'
        )
        AND EXISTS (
            SELECT 1
            FROM dynamicbusiness.ent_duty_post_t1 AS manager
            WHERE manager.deleted = false
              AND manager.custom_fields ->> 'managementUnitRegistry' = 'department'
              AND manager.custom_fields ->> 'managementUnitId' = dept.id::text
              AND manager.name LIKE '%经理'
              AND manager.name NOT LIKE '%副%'
        )
  );

UPDATE dynamicbusiness.ent_emergency_command_roster_t1 AS roster
SET post_a_id = NULL,
    updater = 'V445',
    update_time = CURRENT_TIMESTAMP
WHERE roster.deleted = false
  AND roster.post_a_id IN (
      SELECT duty.id::text
      FROM dynamicbusiness.ent_duty_post_t1 AS duty
      JOIN dynamicbusiness.ent_department_t1 AS dept
        ON dept.deleted = false
       AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
       AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
      WHERE duty.deleted = false
        AND (duty.name = dept.name || '负责人' OR duty.name = split_part(dept.name, '（', 1) || '负责人')
        AND EXISTS (
            SELECT 1
            FROM dynamicbusiness.ent_duty_post_t1 AS manager
            WHERE manager.deleted = false
              AND manager.custom_fields ->> 'managementUnitRegistry' = 'department'
              AND manager.custom_fields ->> 'managementUnitId' = dept.id::text
              AND manager.name LIKE '%经理'
              AND manager.name NOT LIKE '%副%'
        )
  );

UPDATE dynamicbusiness.ent_emergency_command_roster_t1 AS roster
SET post_b_id = NULL,
    updater = 'V445',
    update_time = CURRENT_TIMESTAMP
WHERE roster.deleted = false
  AND roster.post_b_id IN (
      SELECT duty.id::text
      FROM dynamicbusiness.ent_duty_post_t1 AS duty
      JOIN dynamicbusiness.ent_department_t1 AS dept
        ON dept.deleted = false
       AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
       AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
      WHERE duty.deleted = false
        AND (duty.name = dept.name || '负责人' OR duty.name = split_part(dept.name, '（', 1) || '负责人')
        AND EXISTS (
            SELECT 1
            FROM dynamicbusiness.ent_duty_post_t1 AS manager
            WHERE manager.deleted = false
              AND manager.custom_fields ->> 'managementUnitRegistry' = 'department'
              AND manager.custom_fields ->> 'managementUnitId' = dept.id::text
              AND manager.name LIKE '%经理'
              AND manager.name NOT LIKE '%副%'
        )
  );

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET deleted = true,
    updater = 'V445',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_department_t1 AS dept
WHERE dept.deleted = false
  AND duty.deleted = false
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
  AND (duty.name = dept.name || '负责人' OR duty.name = split_part(dept.name, '（', 1) || '负责人')
  AND EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_duty_post_t1 AS manager
      WHERE manager.deleted = false
        AND manager.custom_fields ->> 'managementUnitRegistry' = 'department'
        AND manager.custom_fields ->> 'managementUnitId' = dept.id::text
        AND manager.name LIKE '%经理'
        AND manager.name NOT LIKE '%副%'
  );

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET name = regexp_replace(duty.name, '负责人$', '经理'),
    updater = 'V445',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_department_t1 AS dept
WHERE dept.deleted = false
  AND duty.deleted = false
  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
  AND (duty.name = dept.name || '负责人' OR duty.name = split_part(dept.name, '（', 1) || '负责人')
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_duty_post_t1 AS manager
      WHERE manager.deleted = false
        AND manager.id <> duty.id
        AND manager.custom_fields ->> 'managementUnitRegistry' = 'department'
        AND manager.custom_fields ->> 'managementUnitId' = dept.id::text
        AND manager.name LIKE '%经理'
        AND manager.name NOT LIKE '%副%'
  );

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET name = '作业区经理',
    updater = 'V445',
    update_time = CURRENT_TIMESTAMP
WHERE duty.deleted = false
  AND duty.name = '作业区负责人';

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET name = COALESCE(
        (
            SELECT regexp_replace(manager.name, '经理$', '副经理')
            FROM dynamicbusiness.ent_duty_post_t1 AS manager
            WHERE manager.deleted = false
              AND manager.custom_fields ->> 'managementUnitRegistry' = duty.custom_fields ->> 'managementUnitRegistry'
              AND manager.custom_fields ->> 'managementUnitId' = duty.custom_fields ->> 'managementUnitId'
              AND manager.name LIKE '%经理'
              AND manager.name NOT LIKE '%副%'
            ORDER BY CASE
                WHEN manager.name = regexp_replace(duty.name, '副职$', '经理') THEN 0
                ELSE 1
            END,
            manager.id
            LIMIT 1
        ),
        regexp_replace(duty.name, '副职$', '副经理')
    ),
    updater = 'V445',
    update_time = CURRENT_TIMESTAMP
WHERE duty.deleted = false
  AND duty.name LIKE '%副职';
