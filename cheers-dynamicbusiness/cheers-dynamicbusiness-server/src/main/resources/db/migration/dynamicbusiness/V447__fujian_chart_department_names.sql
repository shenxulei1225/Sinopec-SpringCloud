-- 指挥图上的部门名和公司里的部门名有两处不一样。
-- 管道工程部用管道部的经理、副经理。纪委办公室（综合监督部）用纪委办公室的经理、副主任。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergency_command_roster_t1 AS roster
SET department_id = source.department_id,
    post_a_id = source.post_a_id,
    post_b_id = source.post_b_id,
    supervising_leader_id = NULL,
    manager_id = NULL,
    deputy_manager_id = NULL,
    updater = 'V447',
    update_time = CURRENT_TIMESTAMP
FROM (VALUES
    ('管道工程部', '管道部'),
    ('纪委办公室（综合监督部）', '纪委办公室')
) AS alias(chart_name, dept_name)
JOIN dynamicbusiness.ent_emergency_command_roster_t1 AS source
  ON source.deleted = false
 AND source.unit_registry = 'organization'
 AND source.unit_id = '82'
 AND source.department_name = alias.dept_name
WHERE roster.deleted = false
  AND roster.unit_registry = 'organization'
  AND roster.unit_id = '82'
  AND roster.plan_id = source.plan_id
  AND roster.department_name = alias.chart_name
  AND source.post_a_id IS NOT NULL;
