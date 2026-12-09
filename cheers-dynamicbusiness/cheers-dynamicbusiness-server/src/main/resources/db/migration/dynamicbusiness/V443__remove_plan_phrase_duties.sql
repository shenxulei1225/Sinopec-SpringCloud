-- 预案里的「主管领导、主要负责人、负责人、全体员工、分管领导」被建成了职务。
-- 这些不是部门上的职务。部门上原来的经理、副职、主任等保留。应急专家保留。
-- 只停用这些职务和上面的任职。账号不删。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.dynamic_duty_post_user AS assigned
SET deleted = true,
    updater = 'V443',
    update_time = CURRENT_TIMESTAMP
WHERE assigned.deleted = false
  AND assigned.duty_post_id IN (
      SELECT duty.id
      FROM dynamicbusiness.ent_duty_post_t1 AS duty
      WHERE duty.deleted = false
        AND (
            (duty.creator = 'V397'
                AND (duty.name LIKE '%主管领导'
                    OR duty.name LIKE '%主要负责人'
                    OR duty.name LIKE '%全体员工'
                    OR (duty.name LIKE '%负责人' AND duty.name NOT LIKE '%主要负责人')))
            OR (duty.creator = 'unit-roster'
                AND duty.name IN ('主要负责人', '分管领导', '负责人'))
        )
  );

UPDATE dynamicbusiness.ent_emergency_command_roster_t1 AS roster
SET post_a_id = NULL,
    updater = 'V443',
    update_time = CURRENT_TIMESTAMP
WHERE roster.deleted = false
  AND roster.post_a_id IN (
      SELECT duty.id::text
      FROM dynamicbusiness.ent_duty_post_t1 AS duty
      WHERE duty.deleted = false
        AND (
            (duty.creator = 'V397'
                AND (duty.name LIKE '%主管领导'
                    OR duty.name LIKE '%主要负责人'
                    OR duty.name LIKE '%全体员工'
                    OR (duty.name LIKE '%负责人' AND duty.name NOT LIKE '%主要负责人')))
            OR (duty.creator = 'unit-roster'
                AND duty.name IN ('主要负责人', '分管领导', '负责人'))
        )
  );

UPDATE dynamicbusiness.ent_emergency_command_roster_t1 AS roster
SET post_b_id = NULL,
    updater = 'V443',
    update_time = CURRENT_TIMESTAMP
WHERE roster.deleted = false
  AND roster.post_b_id IN (
      SELECT duty.id::text
      FROM dynamicbusiness.ent_duty_post_t1 AS duty
      WHERE duty.deleted = false
        AND (
            (duty.creator = 'V397'
                AND (duty.name LIKE '%主管领导'
                    OR duty.name LIKE '%主要负责人'
                    OR duty.name LIKE '%全体员工'
                    OR (duty.name LIKE '%负责人' AND duty.name NOT LIKE '%主要负责人')))
            OR (duty.creator = 'unit-roster'
                AND duty.name IN ('主要负责人', '分管领导', '负责人'))
        )
  );

UPDATE dynamicbusiness.ent_duty_post_t1 AS duty
SET deleted = true,
    updater = 'V443',
    update_time = CURRENT_TIMESTAMP
WHERE duty.deleted = false
  AND (
      (duty.creator = 'V397'
          AND (duty.name LIKE '%主管领导'
              OR duty.name LIKE '%主要负责人'
              OR duty.name LIKE '%全体员工'
              OR (duty.name LIKE '%负责人' AND duty.name NOT LIKE '%主要负责人')))
      OR (duty.creator = 'unit-roster'
          AND duty.name IN ('主要负责人', '分管领导', '负责人'))
  );
