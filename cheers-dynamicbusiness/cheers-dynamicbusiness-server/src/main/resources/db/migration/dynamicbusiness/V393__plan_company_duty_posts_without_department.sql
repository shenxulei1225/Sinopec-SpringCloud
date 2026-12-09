-- 公司没有对应部门时，预案里的这条职务挂在这家公司上。
-- 已经挂在部门上的不再插一条。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.ent_duty_post_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, parent_id, sort,
    custom_fields, creator, deleted
)
SELECT
    1,
    'duty_post',
    2583,
    needed.post_name,
    'duty-plan-organization-' || company.id || '-' || needed.slot,
    1,
    0,
    200 + needed.sort_no,
    jsonb_build_object('managementUnitRegistry', 'organization', 'managementUnitId', company.id),
    'V393',
    false
FROM dynamicbusiness.ent_organization_t1 AS company
JOIN (
    VALUES
        (10, '办公室经理', 'office-manager'),
        (11, '组织党群部经理', 'party-org-manager'),
        (12, '战略执行部经理', 'strategy-manager'),
        (13, '财务部经理', 'finance-manager'),
        (14, '管道工程部经理', 'pipeline-manager'),
        (15, '质量安全环保部经理', 'hse-manager'),
        (16, '纪委办公室（综合监督部）经理', 'discipline-office-manager')
) AS needed(sort_no, post_name, slot) ON true
WHERE company.deleted = false
  AND company.model_id IN (2970, 2971, 2972)
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_duty_post_t1 AS existing
      WHERE existing.deleted = false
        AND existing.name = needed.post_name
        AND (
            (
                existing.custom_fields ->> 'managementUnitRegistry' = 'organization'
                AND existing.custom_fields ->> 'managementUnitId' = company.id::text
            )
            OR (
                existing.custom_fields ->> 'managementUnitRegistry' = 'department'
                AND existing.custom_fields ->> 'managementUnitId' IN (
                    SELECT department.id::text
                    FROM dynamicbusiness.ent_department_t1 AS department
                    WHERE department.deleted = false
                      AND department.organization_id = company.id
                )
            )
        )
  );
