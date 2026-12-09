-- 应急指挥里，小组和部门各有自己的职务。
-- 这份名单在应急指挥人员配置的「节点职务」页签里维护。预案上的下拉只读这里。
-- 先写入现在各预案里重复出现的节点。可多条的职务，预案上可以加多行。
-- 再执行一次不会重复插入。

CREATE TABLE IF NOT EXISTS dynamicbusiness.emergency_command_node (
    id bigserial PRIMARY KEY,
    tenant_id bigint NOT NULL,
    node_kind varchar(8) NOT NULL,
    node_name varchar(64) NOT NULL,
    sort_no integer NOT NULL DEFAULT 0,
    deleted boolean NOT NULL DEFAULT false
);

CREATE UNIQUE INDEX IF NOT EXISTS emergency_command_node_name_uk
    ON dynamicbusiness.emergency_command_node (tenant_id, node_name)
    WHERE deleted = false;

CREATE TABLE IF NOT EXISTS dynamicbusiness.emergency_command_node_duty (
    id bigserial PRIMARY KEY,
    tenant_id bigint NOT NULL,
    node_id bigint NOT NULL,
    duty_name varchar(64) NOT NULL,
    repeatable boolean NOT NULL DEFAULT false,
    sort_no integer NOT NULL DEFAULT 0,
    deleted boolean NOT NULL DEFAULT false
);

CREATE UNIQUE INDEX IF NOT EXISTS emergency_command_node_duty_name_uk
    ON dynamicbusiness.emergency_command_node_duty (tenant_id, node_id, duty_name)
    WHERE deleted = false;

INSERT INTO dynamicbusiness.emergency_command_node (tenant_id, node_kind, node_name, sort_no)
SELECT tenant_id, kind, name, sort_no
FROM (
    SELECT DISTINCT tenant_id FROM dynamicbusiness.ent_emergentcy_plan_t1 WHERE deleted = false
) AS tenants
CROSS JOIN (
    VALUES
        ('小组', '现场工作组', 1),
        ('小组', '领导小组', 2),
        ('小组', '领导小组办公室', 3),
        ('小组', '信息新闻组', 4),
        ('小组', '应急专家组', 5),
        ('部门', '部门', 6)
) AS seed(kind, name, sort_no)
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.emergency_command_node AS existing
    WHERE existing.tenant_id = tenants.tenant_id
      AND existing.node_name = seed.name
      AND existing.deleted = false
);

INSERT INTO dynamicbusiness.emergency_command_node_duty (tenant_id, node_id, duty_name, repeatable, sort_no)
SELECT node.tenant_id, node.id, seed.duty_name, seed.repeatable, seed.sort_no
FROM dynamicbusiness.emergency_command_node AS node
JOIN (
    VALUES
        ('现场工作组', '组长', false, 1),
        ('现场工作组', '副组长', false, 2),
        ('现场工作组', '有关人员', true, 3),
        ('现场工作组', '专家', true, 4),
        ('领导小组', '组长', false, 1),
        ('领导小组', '副组长', false, 2),
        ('领导小组', '成员', true, 3),
        ('领导小组办公室', '主任', false, 1),
        ('领导小组办公室', '副主任', false, 2),
        ('领导小组办公室', '成员', true, 3),
        ('信息新闻组', '成员', true, 1),
        ('应急专家组', '成员', true, 1),
        ('部门', '负责人', false, 1)
) AS seed(node_name, duty_name, repeatable, sort_no)
    ON seed.node_name = node.node_name
WHERE node.deleted = false
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.emergency_command_node_duty AS existing
      WHERE existing.node_id = node.id
        AND existing.duty_name = seed.duty_name
        AND existing.deleted = false
  );

UPDATE dynamicbusiness.emergency_command_node
SET sort_no = CASE node_name
    WHEN '现场工作组' THEN 1
    WHEN '领导小组' THEN 2
    WHEN '领导小组办公室' THEN 3
    WHEN '信息新闻组' THEN 4
    WHEN '应急专家组' THEN 5
    WHEN '部门' THEN 6
    ELSE sort_no
END
WHERE deleted = false
  AND node_name IN ('现场工作组', '领导小组', '领导小组办公室', '信息新闻组', '应急专家组', '部门');
