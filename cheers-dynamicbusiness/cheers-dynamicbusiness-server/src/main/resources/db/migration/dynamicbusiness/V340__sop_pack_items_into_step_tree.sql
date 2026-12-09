-- 标准检查项包里已有的检查项，步骤树列仍是空数组，详情只读步骤树列，所以页面是空的。
-- 同一业务编码下，把已有检查项包写成步骤节点，并给空的流程图补一条顺序预览。
-- 只补步骤树和流程图都还是空的版本。打开页面不再读检查项包。
SET search_path TO dynamicbusiness;

WITH pack_counts AS (
    SELECT s.tenant_id, s.code, s.id AS source_id, count(*) AS item_count
    FROM ent_sop_t1 s
    JOIN dynamic_sop_item_pack p
      ON p.tenant_id = s.tenant_id
     AND p.sop_id = s.id
     AND p.deleted = FALSE
    WHERE s.deleted = FALSE
    GROUP BY s.tenant_id, s.code, s.id
),
chosen AS (
    SELECT DISTINCT ON (tenant_id, code) tenant_id, code, source_id
    FROM pack_counts
    ORDER BY tenant_id, code, item_count DESC, source_id
),
item_rows AS (
    SELECT
        c.tenant_id,
        c.code,
        p.inspection_item_id,
        NULLIF(btrim(i.code), '') AS item_code,
        i.name AS item_name,
        ROW_NUMBER() OVER (PARTITION BY c.tenant_id, c.code ORDER BY p.sort_no, p.id) AS ord
    FROM chosen c
    JOIN dynamic_sop_item_pack p
      ON p.tenant_id = c.tenant_id
     AND p.sop_id = c.source_id
     AND p.deleted = FALSE
    JOIN ent_inspection_item_t1 i
      ON i.id = p.inspection_item_id
     AND i.deleted = FALSE
),
step_trees AS (
    SELECT
        tenant_id,
        code,
        jsonb_build_object(
            'version', 1,
            'nodes', jsonb_agg(
                jsonb_build_object(
                    'nodeKey', 'pack-' || inspection_item_id::text,
                    'order', ord,
                    'parentNodeKey', NULL,
                    'hangTypeCode', 'inspection_item',
                    'refCode', item_code,
                    'refId', inspection_item_id,
                    'title', item_name
                )
                ORDER BY ord
            )
        ) AS step_tree
    FROM item_rows
    GROUP BY tenant_id, code
),
flow_edges AS (
    SELECT
        curr.tenant_id,
        curr.code,
        jsonb_agg(
            jsonb_build_object(
                'from', 'pack-' || prev.inspection_item_id::text,
                'to', 'pack-' || curr.inspection_item_id::text
            )
            ORDER BY curr.ord
        ) AS edges
    FROM item_rows curr
    JOIN item_rows prev
      ON prev.tenant_id = curr.tenant_id
     AND prev.code = curr.code
     AND prev.ord = curr.ord - 1
    GROUP BY curr.tenant_id, curr.code
),
flow_graphs AS (
    SELECT
        r.tenant_id,
        r.code,
        jsonb_build_object(
            'nodes', jsonb_agg(
                jsonb_build_object(
                    'id', 'pack-' || r.inspection_item_id::text,
                    'label', r.item_name
                )
                ORDER BY r.ord
            ),
            'edges', COALESCE(e.edges, '[]'::jsonb)
        ) AS flow_graph
    FROM item_rows r
    LEFT JOIN flow_edges e
      ON e.tenant_id = r.tenant_id
     AND e.code = r.code
    GROUP BY r.tenant_id, r.code, e.edges
)
UPDATE ent_sop_t1 s
SET step_tree_json = CASE
        WHEN s.step_tree_json IS NULL
          OR s.step_tree_json = '[]'::jsonb
          OR s.step_tree_json = '{}'::jsonb
          OR (
              jsonb_typeof(s.step_tree_json) = 'object'
              AND COALESCE(jsonb_array_length(s.step_tree_json -> 'nodes'), 0) = 0
          )
        THEN step_trees.step_tree
        ELSE s.step_tree_json
    END,
    flow_graph_json = CASE
        WHEN s.flow_graph_json IS NULL
          OR s.flow_graph_json = '[]'::jsonb
          OR s.flow_graph_json = '{}'::jsonb
          OR (
              jsonb_typeof(s.flow_graph_json) = 'object'
              AND COALESCE(jsonb_array_length(s.flow_graph_json -> 'nodes'), 0) = 0
          )
        THEN flow_graphs.flow_graph
        ELSE s.flow_graph_json
    END,
    updater = 'flyway-v340',
    update_time = CURRENT_TIMESTAMP
FROM step_trees
JOIN flow_graphs
  ON flow_graphs.tenant_id = step_trees.tenant_id
 AND flow_graphs.code = step_trees.code
WHERE s.deleted = FALSE
  AND s.tenant_id = step_trees.tenant_id
  AND s.code = step_trees.code
  AND (
      s.step_tree_json IS NULL
      OR s.step_tree_json = '[]'::jsonb
      OR s.step_tree_json = '{}'::jsonb
      OR (
          jsonb_typeof(s.step_tree_json) = 'object'
          AND COALESCE(jsonb_array_length(s.step_tree_json -> 'nodes'), 0) = 0
      )
      OR s.flow_graph_json IS NULL
      OR s.flow_graph_json = '[]'::jsonb
      OR s.flow_graph_json = '{}'::jsonb
      OR (
          jsonb_typeof(s.flow_graph_json) = 'object'
          AND COALESCE(jsonb_array_length(s.flow_graph_json -> 'nodes'), 0) = 0
      )
  );
