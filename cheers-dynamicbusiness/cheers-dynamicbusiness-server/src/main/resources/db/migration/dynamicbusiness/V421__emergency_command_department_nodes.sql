-- 牵头部门和机关各部门、各具体部门是不同节点。将来按预案区分职责时不能并成一个「部门」。
-- 指挥部、队伍不算部门。值班室仍是单独节点，不放进部门。
-- 席位上写了「负责人」的才写入职务。没有席位的只建节点。

INSERT INTO dynamicbusiness.emergency_command_node (tenant_id, node_kind, node_name, sort_no)
SELECT DISTINCT source.tenant_id, '部门', source.node_name, 300
FROM (
    SELECT p.tenant_id, btrim(g->>'name') AS node_name
    FROM dynamicbusiness.ent_emergentcy_plan_t1 AS p
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(p.custom_fields->'command_org_template'->'levels', '[]'::jsonb)) AS lvl
    CROSS JOIN LATERAL jsonb_array_elements(COALESCE(lvl->'groups', '[]'::jsonb)) AS g
    WHERE p.deleted = false
) AS source
WHERE source.node_name IN (
    '牵头部门',
    '机关各部门',
    '公司相关职能部门',
    '职能部门、所属单位',
    'LNG工程部',
    '党委组织与宣传部（人力资源部、群众工作部）',
    '公共关系部',
    '办公室（党委办公室）',
    '工程技术部',
    '战略执行部',
    '物资采办部',
    '管道工程部',
    '管道工程部、LNG工程部',
    '纪委办公室（综合监督部）',
    '财务部',
    '质量安全环保部'
)
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.emergency_command_node AS existing
      WHERE existing.tenant_id = source.tenant_id
        AND existing.node_name = source.node_name
        AND existing.deleted = false
  );

INSERT INTO dynamicbusiness.emergency_command_node_duty (tenant_id, node_id, duty_name, repeatable, sort_no)
SELECT DISTINCT node.tenant_id, node.id, '负责人', false, 1
FROM dynamicbusiness.emergency_command_node AS node
WHERE node.deleted = false
  AND node.node_kind = '部门'
  AND node.node_name <> '机关各部门'
  AND node.node_name <> '公司相关职能部门'
  AND node.node_name <> '职能部门、所属单位'
  AND EXISTS (
      SELECT 1
      FROM dynamicbusiness.ent_emergentcy_plan_t1 AS p
      CROSS JOIN LATERAL jsonb_array_elements(COALESCE(p.custom_fields->'command_org_template'->'levels', '[]'::jsonb)) AS lvl
      CROSS JOIN LATERAL jsonb_array_elements(COALESCE(lvl->'groups', '[]'::jsonb)) AS g
      CROSS JOIN LATERAL jsonb_array_elements(COALESCE(g->'seats', '[]'::jsonb)) AS s
      WHERE p.deleted = false
        AND p.tenant_id = node.tenant_id
        AND btrim(g->>'name') = node.node_name
        AND btrim(s->>'role') = '负责人'
  )
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.emergency_command_node_duty AS existing
      WHERE existing.node_id = node.id
        AND existing.duty_name = '负责人'
        AND existing.deleted = false
  );
