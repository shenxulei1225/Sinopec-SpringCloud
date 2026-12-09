-- 值班室、值班机构也是指挥机构里的节点。不按小组或部门分类。
-- 已经有同名节点时不再插入。席位上的「负责人」一并写入。

INSERT INTO dynamicbusiness.emergency_command_node (tenant_id, node_kind, node_name, sort_no)
SELECT DISTINCT source.tenant_id, '节点', source.node_name, 200
FROM (
    SELECT p.tenant_id, btrim(g->>'name') AS node_name
    FROM dynamicbusiness.ent_emergentcy_plan_t1 AS p
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(p.custom_fields->'command_org_template'->'levels', '[]'::jsonb)) AS lvl
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(lvl->'groups', '[]'::jsonb)) AS g
    WHERE p.deleted = false
      AND btrim(g->>'name') LIKE '%值班%'
) AS source
WHERE source.node_name <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.emergency_command_node AS existing
      WHERE existing.tenant_id = source.tenant_id
        AND existing.node_name = source.node_name
        AND existing.deleted = false
  );

INSERT INTO dynamicbusiness.emergency_command_node_duty (tenant_id, node_id, duty_name, repeatable, sort_no)
SELECT DISTINCT node.tenant_id, node.id, source.duty_name, false, 1
FROM (
    SELECT p.tenant_id, btrim(g->>'name') AS node_name, btrim(s->>'role') AS duty_name
    FROM dynamicbusiness.ent_emergentcy_plan_t1 AS p
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(p.custom_fields->'command_org_template'->'levels', '[]'::jsonb)) AS lvl
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(lvl->'groups', '[]'::jsonb)) AS g
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(g->'seats', '[]'::jsonb)) AS s
    WHERE p.deleted = false
      AND btrim(g->>'name') LIKE '%值班%'
) AS source
JOIN dynamicbusiness.emergency_command_node AS node
    ON node.tenant_id = source.tenant_id
   AND node.node_name = source.node_name
   AND node.deleted = false
WHERE source.duty_name <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.emergency_command_node_duty AS existing
      WHERE existing.node_id = node.id
        AND existing.duty_name = source.duty_name
        AND existing.deleted = false
  );
