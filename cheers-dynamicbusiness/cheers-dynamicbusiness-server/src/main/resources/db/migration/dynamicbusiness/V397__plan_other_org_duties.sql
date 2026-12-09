-- 生产安全事故综合应急预案里，还没有职务的部门框补上职务。
-- 机关部门用已经有的部门经理。牵头部门、管道工程部和 LNG 工程部、应急值班用这两个部门的经理。
-- 专项领导小组点名的主管领导、负责人、主要负责人和全体员工，挂到管道部或 LNG 工程部。应急专家先补部门再挂职务。
-- 每个新职务建一个人，姓名用人名。已经有的同名职务和人员不再建。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{command_org_template,levels}',
        (
            SELECT jsonb_agg(level_row.level_json ORDER BY level_row.level_ord)
            FROM (
                SELECT
                    lvl.ord AS level_ord,
                    jsonb_set(lvl.level, '{groups}', (
                        SELECT jsonb_agg(
                            CASE
                                WHEN jsonb_array_length(COALESCE(g.grp -> 'seats', '[]'::jsonb)) = 0
                                     AND spec.seats IS NOT NULL
                                    THEN jsonb_set(g.grp, '{seats}', spec.seats)
                                ELSE jsonb_set(g.grp, '{seats}', (
                                    SELECT COALESCE(jsonb_agg(
                                        CASE
                                            WHEN seat.seat ->> 'postName' = '专家'
                                                THEN jsonb_set(seat.seat, '{postName}', '"应急专家"')
                                            ELSE seat.seat
                                        END
                                        ORDER BY seat.ord
                                    ), '[]'::jsonb)
                                    FROM jsonb_array_elements(COALESCE(g.grp -> 'seats', '[]'::jsonb))
                                        WITH ORDINALITY AS seat(seat, ord)
                                ))
                            END
                            ORDER BY g.ord
                        )
                        FROM jsonb_array_elements(lvl.level -> 'groups') WITH ORDINALITY AS g(grp, ord)
                        LEFT JOIN (
                            VALUES
                                ('办公室（党委办公室）', '[{"role":"负责人","postName":"办公室经理"}]'::jsonb),
                                ('党委组织与宣传部（人力资源部、群众工作部）', '[{"role":"负责人","postName":"组织党群部经理"}]'::jsonb),
                                ('公共关系部', '[{"role":"负责人","postName":"公共关系部经理"}]'::jsonb),
                                ('公司应急领导小组办公室', '[{"role":"主任","postName":"办公室经理"}]'::jsonb),
                                ('工程技术部', '[{"role":"负责人","postName":"工程技术部经理"}]'::jsonb),
                                ('应急专家组', '[{"role":"成员","postName":"应急专家"}]'::jsonb),
                                ('应急值班室', '[{"role":"负责人","postName":"管道工程部经理"},{"role":"负责人","postName":"LNG工程部经理"}]'::jsonb),
                                ('应急值班机构', '[{"role":"负责人","postName":"管道工程部经理"},{"role":"负责人","postName":"LNG工程部经理"}]'::jsonb),
                                ('战略执行部', '[{"role":"负责人","postName":"战略执行部经理"}]'::jsonb),
                                ('物资采办部', '[{"role":"负责人","postName":"物资采办部经理"}]'::jsonb),
                                ('牵头部门', '[{"role":"负责人","postName":"管道工程部经理"},{"role":"负责人","postName":"LNG工程部经理"}]'::jsonb),
                                ('管道工程部、LNG工程部', '[{"role":"负责人","postName":"管道工程部经理"},{"role":"负责人","postName":"LNG工程部经理"}]'::jsonb),
                                ('纪委办公室（综合监督部）', '[{"role":"负责人","postName":"纪委办公室（综合监督部）经理"}]'::jsonb),
                                ('财务部', '[{"role":"负责人","postName":"财务部经理"}]'::jsonb),
                                ('质量安全环保部', '[{"role":"负责人","postName":"质量安全环保部经理"}]'::jsonb),
                                ('信息新闻组', '[{"role":"成员","postName":"组织党群部经理"},{"role":"成员","postName":"办公室经理"}]'::jsonb)
                        ) AS spec(group_name, seats) ON spec.group_name = g.grp ->> 'name'
                    )) AS level_json
                FROM jsonb_array_elements(plan.custom_fields -> 'command_org_template' -> 'levels')
                    WITH ORDINALITY AS lvl(level, ord)
            ) AS level_row
        )
    ),
    updater = 'V397',
    update_time = CURRENT_TIMESTAMP
WHERE plan.deleted = false
  AND plan.name = '生产安全事故综合应急预案';

INSERT INTO dynamicbusiness.ent_department_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id,
    organization_id, custom_fields, creator, deleted
)
SELECT
    1,
    'department',
    2579,
    '应急专家组',
    'plan-dept-' || company.id || '-expert',
    1,
    0,
    company.id,
    '{}'::jsonb,
    'V397',
    false
FROM dynamicbusiness.ent_organization_t1 AS company
WHERE company.deleted = false
  AND company.model_id IN (2970, 2971, 2972)
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_department_t1 AS existing
      WHERE existing.deleted = false
        AND existing.organization_id = company.id
        AND existing.name = '应急专家组'
  );

INSERT INTO dynamicbusiness.ent_duty_post_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, creator, deleted
)
SELECT
    1,
    'duty_post',
    2583,
    spec.post_name,
    'duty-plan-department-' || dept.id || '-' || spec.slot,
    1,
    0,
    300 + spec.sort_no,
    jsonb_build_object(
        'managementUnitRegistry', 'department',
        'managementUnitId', dept.id
    ),
    'V397',
    false
FROM dynamicbusiness.ent_organization_t1 AS company
JOIN (
    VALUES
        (1, '管道工程部主管领导', 'pipeline-leader', '管道部'),
        (2, '管道工程部负责人', 'pipeline-head', '管道部'),
        (3, '管道工程部主要负责人', 'pipeline-principal', '管道部'),
        (4, '管道工程部全体员工', 'pipeline-staff', '管道部'),
        (5, 'LNG工程部主管领导', 'lng-leader', 'LNG工程部'),
        (6, 'LNG工程部负责人', 'lng-head', 'LNG工程部'),
        (7, 'LNG工程部主要负责人', 'lng-principal', 'LNG工程部'),
        (8, 'LNG工程部全体员工', 'lng-staff', 'LNG工程部'),
        (9, '应急专家', 'expert', '应急专家组')
) AS spec(sort_no, post_name, slot, dept_name)
    ON true
JOIN dynamicbusiness.ent_department_t1 AS dept
    ON dept.deleted = false
   AND dept.organization_id = company.id
   AND dept.name = spec.dept_name
WHERE company.deleted = false
  AND company.model_id IN (2970, 2971, 2972)
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_duty_post_t1 AS existing
      WHERE existing.deleted = false
        AND existing.name = spec.post_name
        AND existing.custom_fields ->> 'managementUnitRegistry' = 'department'
        AND existing.custom_fields ->> 'managementUnitId' = dept.id::text
  );

INSERT INTO dynamicbusiness.ent_user_account_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, mobile, department_id, creator, deleted
)
SELECT
    1,
    'user_account',
    2580,
    holder.person_name,
    'plan-holder-' || holder.duty_id,
    1,
    0,
    0,
    '{}'::jsonb,
    '137' || lpad(holder.duty_id::text, 8, '0'),
    holder.department_id,
    'V397',
    false
FROM (
    SELECT
        duty.id AS duty_id,
        dept.id AS department_id,
        (ARRAY[
            '赵','钱','孙','李','周','吴','郑','王','冯','陈','褚','卫',
            '蒋','沈','韩','杨','朱','秦','尤','许','何','吕','施','张',
            '孔','曹','严','华','金','魏','陶','姜','戚','谢','邹','喻'
        ])[1 + ((row_number() OVER (PARTITION BY dept.organization_id ORDER BY duty.id) + 17 + dept.organization_id) % 36)]
        || (ARRAY[
            '文博','海涛','晓明','建国','志强','嘉树','思远','子轩','浩然','明哲',
            '承志','景行','书恒','安国','德成','启明'
        ])[1 + ((row_number() OVER (PARTITION BY dept.organization_id ORDER BY duty.id) * 5 + dept.organization_id) % 16)]
            AS person_name
    FROM dynamicbusiness.ent_duty_post_t1 AS duty
    JOIN dynamicbusiness.ent_department_t1 AS dept
      ON dept.deleted = false
     AND duty.custom_fields ->> 'managementUnitRegistry' = 'department'
     AND dept.id = (duty.custom_fields ->> 'managementUnitId')::bigint
    WHERE duty.deleted = false
      AND duty.creator = 'V397'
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
    'V397',
    false
FROM dynamicbusiness.ent_user_account_t1 AS person
WHERE person.deleted = false
  AND person.creator = 'V397'
  AND person.code LIKE 'plan-holder-%'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_duty_post_user AS held
      WHERE held.deleted = false
        AND held.tenant_id = 1
        AND held.user_id = person.id
        AND held.duty_post_id = substring(person.code FROM 'plan-holder-(.*)')::bigint
  );
