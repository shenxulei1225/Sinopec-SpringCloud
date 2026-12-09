-- 每份预案自己的小组和办公室。名称以「组」或「办公室」结尾的框才算。
-- 部门名称里带「组」或「办公室」的，不进这份名单。
-- 同一名称在多份预案里出现时，只建一个节点，再分别挂到这些预案上。
-- 席位上已经写下的职务一并写入。没有席位的组只建节点，不补职务。

CREATE TABLE IF NOT EXISTS dynamicbusiness.emergency_command_node_plan (
    id bigserial PRIMARY KEY,
    tenant_id bigint NOT NULL,
    node_id bigint NOT NULL,
    plan_id bigint NOT NULL,
    deleted boolean NOT NULL DEFAULT false
);

CREATE UNIQUE INDEX IF NOT EXISTS emergency_command_node_plan_uk
    ON dynamicbusiness.emergency_command_node_plan (tenant_id, node_id, plan_id)
    WHERE deleted = false;

INSERT INTO dynamicbusiness.emergency_command_node (tenant_id, node_kind, node_name, sort_no)
SELECT DISTINCT source.tenant_id, '小组', source.node_name, 100
FROM (
    SELECT p.tenant_id, btrim(g->>'name') AS node_name
    FROM dynamicbusiness.ent_emergentcy_plan_t1 AS p
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(p.custom_fields->'command_org_template'->'levels', '[]'::jsonb)) AS lvl
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(lvl->'groups', '[]'::jsonb)) AS g
    WHERE p.deleted = false
      AND (
          btrim(g->>'name') LIKE '%组'
          OR btrim(g->>'name') LIKE '%办公室'
      )
) AS source
WHERE source.node_name <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.emergency_command_node AS existing
      WHERE existing.tenant_id = source.tenant_id
        AND existing.node_name = source.node_name
        AND existing.deleted = false
  );

INSERT INTO dynamicbusiness.emergency_command_node_plan (tenant_id, node_id, plan_id)
SELECT DISTINCT source.tenant_id, node.id, source.plan_id
FROM (
    SELECT p.tenant_id, p.id AS plan_id, btrim(g->>'name') AS node_name
    FROM dynamicbusiness.ent_emergentcy_plan_t1 AS p
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(p.custom_fields->'command_org_template'->'levels', '[]'::jsonb)) AS lvl
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(lvl->'groups', '[]'::jsonb)) AS g
    WHERE p.deleted = false
      AND (
          btrim(g->>'name') LIKE '%组'
          OR btrim(g->>'name') LIKE '%办公室'
      )
) AS source
JOIN dynamicbusiness.emergency_command_node AS node
    ON node.tenant_id = source.tenant_id
   AND node.node_name = source.node_name
   AND node.deleted = false
WHERE source.node_name <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.emergency_command_node_plan AS existing
      WHERE existing.node_id = node.id
        AND existing.plan_id = source.plan_id
        AND existing.deleted = false
  );

INSERT INTO dynamicbusiness.emergency_command_node_duty (tenant_id, node_id, duty_name, repeatable, sort_no)
SELECT DISTINCT node.tenant_id,
       node.id,
       source.duty_name,
       source.duty_name IN ('成员', '组员', '有关人员', '专家'),
       CASE source.duty_name
           WHEN '组长' THEN 1
           WHEN '副组长' THEN 2
           WHEN '主任' THEN 3
           WHEN '副主任' THEN 4
           WHEN '成员' THEN 5
           WHEN '组员' THEN 6
           WHEN '有关人员' THEN 7
           WHEN '专家' THEN 8
           ELSE 9
       END
FROM (
    SELECT p.tenant_id, btrim(g->>'name') AS node_name, btrim(s->>'role') AS duty_name
    FROM dynamicbusiness.ent_emergentcy_plan_t1 AS p
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(p.custom_fields->'command_org_template'->'levels', '[]'::jsonb)) AS lvl
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(lvl->'groups', '[]'::jsonb)) AS g
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(g->'seats', '[]'::jsonb)) AS s
    WHERE p.deleted = false
      AND (
          btrim(g->>'name') LIKE '%组'
          OR btrim(g->>'name') LIKE '%办公室'
      )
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
