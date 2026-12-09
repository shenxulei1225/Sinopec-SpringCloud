-- 生产安全事故综合应急预案里，公司应急领导小组的职务补到职务目录。
-- 集团、省公司、分公司各有一套。作业区、场站、管线不建这些公司领导职务。
-- 能对上部门的，挂在该部门上。对不上部门的，挂在这家公司上。
-- 同一单元上已经有同名职务的不再插入。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.ent_duty_post_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, creator, deleted
)
SELECT
    1,
    'duty_post',
    2583,
    seat.post_name,
    'duty-plan-' || seat.host_registry || '-' || seat.host_id || '-' || seat.slot,
    1,
    0,
    200 + seat.sort_no,
    jsonb_build_object(
        'managementUnitRegistry', seat.host_registry,
        'managementUnitId', seat.host_id
    ),
    'V392',
    false
FROM (
    SELECT
        company.id AS host_id,
        'organization'::text AS host_registry,
        leader.post_name,
        leader.slot,
        leader.sort_no
    FROM dynamicbusiness.ent_organization_t1 AS company
    JOIN (
        VALUES
            (1, '党委书记', 'party-secretary'),
            (2, '总经理', 'general-manager'),
            (3, '党委副书记', 'deputy-party-secretary'),
            (4, '副总经理', 'deputy-general-manager'),
            (5, '总会计师', 'chief-accountant'),
            (6, '纪委书记', 'discipline-secretary'),
            (20, 'LNG工程部经理', 'lng-manager'),
            (21, '工程技术部经理', 'engineering-manager'),
            (22, '物资采办部经理', 'procurement-manager'),
            (23, '公共关系部经理', 'public-relations-manager'),
            (24, '工程造价管理中心经理', 'cost-manager')
    ) AS leader(sort_no, post_name, slot) ON true
    WHERE company.deleted = false
      AND company.model_id IN (2970, 2971, 2972)

    UNION ALL

    SELECT
        department.id,
        'department',
        mapped.post_name,
        mapped.slot,
        mapped.sort_no
    FROM dynamicbusiness.ent_department_t1 AS department
    JOIN dynamicbusiness.ent_organization_t1 AS company
        ON company.id = department.organization_id
       AND company.deleted = false
       AND company.model_id IN (2970, 2971, 2972)
    JOIN (
        VALUES
            ('办公室（党委办公室）', '办公室经理', 'office-manager', 10),
            ('集团办公室（党组办公室、董事会办公室）', '办公室经理', 'office-manager', 10),
            ('党委组织与宣传部（人力资源部、群众工作部）', '组织党群部经理', 'party-org-manager', 11),
            ('党组组织与宣传部（人力资源部、群众工作部）', '组织党群部经理', 'party-org-manager', 11),
            ('战略执行部', '战略执行部经理', 'strategy-manager', 12),
            ('战略与执行部', '战略执行部经理', 'strategy-manager', 12),
            ('财务部', '财务部经理', 'finance-manager', 13),
            ('管道部', '管道工程部经理', 'pipeline-manager', 14),
            ('质量安全环保部', '质量安全环保部经理', 'hse-manager', 15)
    ) AS mapped(department_name, post_name, slot, sort_no)
        ON department.name = mapped.department_name
    WHERE department.deleted = false

    UNION ALL

    (
        SELECT DISTINCT ON (company.id)
            department.id,
            'department',
            '纪委办公室（综合监督部）经理',
            'discipline-office-manager',
            16
        FROM dynamicbusiness.ent_organization_t1 AS company
        JOIN dynamicbusiness.ent_department_t1 AS department
            ON department.organization_id = company.id
           AND department.deleted = false
           AND department.name IN ('纪委办公室', '综合监督部')
        WHERE company.deleted = false
          AND company.model_id IN (2970, 2971, 2972)
        ORDER BY company.id, CASE department.name WHEN '纪委办公室' THEN 0 ELSE 1 END
    )
) AS seat
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.ent_duty_post_t1 AS existing
    WHERE existing.deleted = false
      AND existing.name = seat.post_name
      AND existing.custom_fields ->> 'managementUnitRegistry' = seat.host_registry
      AND existing.custom_fields ->> 'managementUnitId' = seat.host_id::text
);
