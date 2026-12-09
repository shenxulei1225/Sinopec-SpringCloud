-- 福建省管网和六个作业区：部门上补齐经理、副经理。办公室再补主任。
-- 作业区沿用已经在部门里的人。公司缺的工程管理部补部门和两位任职人。
-- 每份预案上，主要负责人用经理，负责人用副经理。办公室没有副经理时，负责人用副主任。
-- 指挥图写「管道工程部」「纪委办公室（综合监督部）」时，用公司里对应部门的职务。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.ent_department_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id,
    organization_id, custom_fields, creator, deleted
)
SELECT
    1, 'department', 2579, '工程管理部', 'fj-dept-82-engineering',
    1, 0, 82, '{}'::jsonb, 'V446', false
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.ent_department_t1 AS existing
    WHERE existing.deleted = false
      AND existing.organization_id = 82
      AND existing.name = '工程管理部'
);

INSERT INTO dynamicbusiness.ent_duty_post_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, creator, deleted
)
SELECT
    1, 'duty_post', 2583, spec.post_name,
    'duty-fj-' || dept.id || '-' || spec.slot,
    1, 0, spec.sort_no,
    jsonb_build_object('managementUnitRegistry', 'department', 'managementUnitId', dept.id),
    'V446', false
FROM dynamicbusiness.ent_department_t1 AS dept
JOIN LATERAL (
    SELECT * FROM (VALUES
        (1, 'manager', CASE
            WHEN dept.name = '办公室（党委办公室）' THEN '办公室经理'
            WHEN dept.name LIKE '纪委办公室%' THEN '纪委办公室（综合监督部）经理'
            WHEN dept.name LIKE '党委组织与宣传部%' THEN '组织党群部经理'
            ELSE dept.name || '经理'
        END),
        (2, 'deputy', CASE
            WHEN dept.name = '办公室（党委办公室）' THEN '办公室副主任'
            WHEN dept.name LIKE '纪委办公室%' THEN '纪委办公室（综合监督部）副经理'
            WHEN dept.name LIKE '党委组织与宣传部%' THEN '组织党群部副经理'
            ELSE dept.name || '副经理'
        END),
        (3, 'director', CASE
            WHEN dept.name = '办公室（党委办公室）' THEN '办公室主任'
            WHEN dept.name LIKE '纪委办公室%' THEN '纪委办公室主任'
            ELSE NULL
        END)
    ) AS v(sort_no, slot, post_name)
) AS spec ON spec.post_name IS NOT NULL
WHERE dept.deleted = false
  AND (
      dept.organization_id IN (86, 87, 88, 89, 90, 91)
      OR (dept.organization_id = 82 AND dept.name = '工程管理部')
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.ent_duty_post_t1 AS existing
      WHERE existing.deleted = false
        AND existing.code = 'duty-fj-' || dept.id || '-' || spec.slot
  );

INSERT INTO dynamicbusiness.ent_user_account_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, mobile, department_id, creator, deleted
)
SELECT
    1, 'user_account', 2580,
    (ARRAY['赵','钱'])[seat.n] || (ARRAY['文博','海涛'])[seat.n],
    'fj-staff-' || dept.id || '-' || seat.n,
    1, 0, 0, '{}'::jsonb,
    '139' || lpad(dept.id::text, 6, '0') || seat.n,
    dept.id, 'V446', false
FROM dynamicbusiness.ent_department_t1 AS dept
CROSS JOIN (VALUES (1), (2)) AS seat(n)
WHERE dept.deleted = false
  AND dept.organization_id = 82
  AND dept.name = '工程管理部'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.ent_user_account_t1 AS existing
      WHERE existing.deleted = false
        AND existing.code = 'fj-staff-' || dept.id || '-' || seat.n
  );

INSERT INTO dynamicbusiness.dynamic_duty_post_user (
    duty_post_id, user_id, tenant_id, creator, deleted
)
WITH duty_rank AS (
    SELECT
        dept.id AS dept_id,
        duty.id AS duty_id,
        row_number() OVER (
            PARTITION BY dept.id
            ORDER BY CASE
                WHEN duty.name LIKE '%经理' AND duty.name NOT LIKE '%副%' THEN 1
                WHEN duty.name LIKE '%副%' THEN 2
                ELSE 3
            END, duty.id
        ) AS rn
    FROM dynamicbusiness.ent_department_t1 AS dept
    JOIN dynamicbusiness.ent_duty_post_t1 AS duty
      ON duty.deleted = false
     AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
     AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
    WHERE dept.deleted = false
      AND (
          dept.organization_id IN (86, 87, 88, 89, 90, 91)
          OR (dept.organization_id = 82 AND dept.name = '工程管理部')
      )
      AND NOT EXISTS (
          SELECT 1 FROM dynamicbusiness.dynamic_duty_post_user AS held
          WHERE held.deleted = false AND held.duty_post_id = duty.id
      )
),
person_rank AS (
    SELECT
        person.department_id AS dept_id,
        person.id AS user_id,
        row_number() OVER (PARTITION BY person.department_id ORDER BY person.id) AS rn
    FROM dynamicbusiness.ent_user_account_t1 AS person
    WHERE person.deleted = false
      AND person.department_id IN (
          SELECT dept.id FROM dynamicbusiness.ent_department_t1 AS dept
          WHERE dept.deleted = false
            AND (
                dept.organization_id IN (86, 87, 88, 89, 90, 91)
                OR (dept.organization_id = 82 AND dept.name = '工程管理部')
            )
      )
      AND NOT EXISTS (
          SELECT 1 FROM dynamicbusiness.dynamic_duty_post_user AS held
          WHERE held.deleted = false AND held.user_id = person.id
      )
)
SELECT duty_rank.duty_id, person_rank.user_id, 1, 'V446', false
FROM duty_rank
JOIN person_rank
  ON person_rank.dept_id = duty_rank.dept_id
 AND person_rank.rn = duty_rank.rn;

UPDATE dynamicbusiness.ent_emergency_command_roster_t1 AS roster
SET department_id = chosen.department_id,
    post_a_id = chosen.post_a_id,
    post_b_id = chosen.post_b_id,
    supervising_leader_id = NULL,
    manager_id = NULL,
    deputy_manager_id = NULL,
    updater = 'V446',
    update_time = CURRENT_TIMESTAMP
FROM (
    SELECT
        org.id AS unit_id,
        plan.id AS plan_id,
        dept.name AS department_name,
        dept.id::text AS department_id,
        COALESCE(
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND duty.name LIKE '%经理' AND duty.name NOT LIKE '%副%'
                ORDER BY duty.id LIMIT 1
            ),
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND duty.name LIKE '%主任' AND duty.name NOT LIKE '%副%'
                ORDER BY duty.id LIMIT 1
            ),
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND (duty.name = '总经理' OR (duty.name LIKE '%书记' AND duty.name NOT LIKE '%副%') OR duty.name = '应急专家')
                ORDER BY duty.id LIMIT 1
            )
        ) AS post_a_id,
        COALESCE(
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND duty.name LIKE '%副经理'
                ORDER BY duty.id LIMIT 1
            ),
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND (duty.name LIKE '%副主任' OR duty.name LIKE '%副书记' OR duty.name = '副总经理')
                ORDER BY duty.id LIMIT 1
            )
        ) AS post_b_id
    FROM dynamicbusiness.ent_organization_t1 AS org
    JOIN dynamicbusiness.ent_department_t1 AS dept
      ON dept.deleted = false AND dept.organization_id = org.id
    JOIN dynamicbusiness.ent_emergentcy_plan_t1 AS plan
      ON plan.deleted = false
    WHERE org.deleted = false
      AND org.id IN (82, 86, 87, 88, 89, 90, 91)
) AS chosen
WHERE roster.deleted = false
  AND roster.unit_registry = 'organization'
  AND roster.unit_id = chosen.unit_id::text
  AND roster.plan_id = chosen.plan_id::text
  AND roster.department_name = chosen.department_name
  AND chosen.post_a_id IS NOT NULL;

INSERT INTO dynamicbusiness.ent_emergency_command_roster_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, creator, deleted,
    unit_registry, unit_id, plan_id, department_name, department_id, post_a_id, post_b_id
)
SELECT
    1, 'emergency_command_roster', 3401,
    chosen.unit_id || ' ' || chosen.plan_id || ' ' || chosen.department_name,
    'fj-roster-' || chosen.unit_id || '-' || chosen.plan_id || '-' || chosen.department_id,
    1, 0, 0, '{}'::jsonb, 'V446', false,
    'organization', chosen.unit_id::text, chosen.plan_id::text,
    chosen.department_name, chosen.department_id, chosen.post_a_id, chosen.post_b_id
FROM (
    SELECT
        org.id AS unit_id,
        plan.id AS plan_id,
        dept.name AS department_name,
        dept.id::text AS department_id,
        COALESCE(
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND duty.name LIKE '%经理' AND duty.name NOT LIKE '%副%'
                ORDER BY duty.id LIMIT 1
            ),
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND duty.name LIKE '%主任' AND duty.name NOT LIKE '%副%'
                ORDER BY duty.id LIMIT 1
            ),
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND (duty.name = '总经理' OR (duty.name LIKE '%书记' AND duty.name NOT LIKE '%副%') OR duty.name = '应急专家')
                ORDER BY duty.id LIMIT 1
            )
        ) AS post_a_id,
        COALESCE(
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND duty.name LIKE '%副经理'
                ORDER BY duty.id LIMIT 1
            ),
            (
                SELECT duty.id::text
                FROM dynamicbusiness.ent_duty_post_t1 AS duty
                WHERE duty.deleted = false
                  AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND duty.custom_fields ->> 'managementUnitId' = dept.id::text
                  AND (duty.name LIKE '%副主任' OR duty.name LIKE '%副书记' OR duty.name = '副总经理')
                ORDER BY duty.id LIMIT 1
            )
        ) AS post_b_id
    FROM dynamicbusiness.ent_organization_t1 AS org
    JOIN dynamicbusiness.ent_department_t1 AS dept
      ON dept.deleted = false AND dept.organization_id = org.id
    JOIN dynamicbusiness.ent_emergentcy_plan_t1 AS plan
      ON plan.deleted = false
    WHERE org.deleted = false
      AND org.id IN (82, 86, 87, 88, 89, 90, 91)
) AS chosen
WHERE chosen.post_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.ent_emergency_command_roster_t1 AS existing
      WHERE existing.deleted = false
        AND existing.tenant_id = 1
        AND existing.unit_registry = 'organization'
        AND existing.unit_id = chosen.unit_id::text
        AND existing.plan_id = chosen.plan_id::text
        AND existing.department_name = chosen.department_name
  );

INSERT INTO dynamicbusiness.ent_emergency_command_roster_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, creator, deleted,
    unit_registry, unit_id, plan_id, department_name, department_id, post_a_id, post_b_id
)
SELECT
    1, 'emergency_command_roster', 3401,
    '82 ' || plan.id || ' ' || alias.chart_name,
    'fj-roster-82-' || plan.id || '-' || alias.slot,
    1, 0, 0, '{}'::jsonb, 'V446', false,
    'organization', '82', plan.id::text,
    alias.chart_name, dept.id::text, source.post_a_id, source.post_b_id
FROM dynamicbusiness.ent_emergentcy_plan_t1 AS plan
JOIN (VALUES
    ('管道工程部', '管道部', 'pipe'),
    ('纪委办公室（综合监督部）', '纪委办公室', 'discipline')
) AS alias(chart_name, dept_name, slot) ON true
JOIN dynamicbusiness.ent_department_t1 AS dept
  ON dept.deleted = false AND dept.organization_id = 82 AND dept.name = alias.dept_name
JOIN dynamicbusiness.ent_emergency_command_roster_t1 AS source
  ON source.deleted = false
 AND source.unit_registry = 'organization'
 AND source.unit_id = '82'
 AND source.plan_id = plan.id::text
 AND source.department_name = dept.name
WHERE plan.deleted = false
  AND source.post_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.ent_emergency_command_roster_t1 AS existing
      WHERE existing.deleted = false
        AND existing.tenant_id = 1
        AND existing.unit_registry = 'organization'
        AND existing.unit_id = '82'
        AND existing.plan_id = plan.id::text
        AND existing.department_name = alias.chart_name
  );
