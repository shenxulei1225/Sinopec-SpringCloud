-- 数据页筛选栏点一本专家库时，右边只列挂在这本库上的专家。
-- 四本库和专家的挂接已经在导入时写下。这里只补分类栏到名单的筛选线。
-- 车辆交通、公共文化、群体性没有专家表，不建空的专家库分类。

SET search_path TO dynamicbusiness;

UPDATE dynamic_category
SET sort = CASE code
        WHEN 'expert-plan-network' THEN 1
        WHEN 'expert-plan-public-health' THEN 2
        WHEN 'expert-plan-production-safety' THEN 3
        WHEN 'expert-plan-natural-disaster' THEN 4
        ELSE sort
    END,
    updater = 'V409',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND category_type_code = 'emergency_expert'
  AND code IN (
      'expert-plan-network',
      'expert-plan-public-health',
      'expert-plan-production-safety',
      'expert-plan-natural-disaster'
  );

INSERT INTO dm_data_tab_column_relation (
    entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
    from_type_code, to_type_code, relation_meta, creator, tenant_id, layout_id, deleted
)
SELECT
    r.entity_type_code,
    'edge-expert-lib-filter-' || r.layout_id::text,
    r.to_column_identity,
    r.from_column_identity,
    'CATEGORY_ENTITY',
    r.to_type_code,
    r.from_type_code,
    '{"edgeAction":"filter","enabledInteractions":[]}'::jsonb,
    'V409',
    r.tenant_id,
    r.layout_id,
    false
FROM dm_data_tab_column_relation r
WHERE r.deleted = false
  AND r.entity_type_code = 'emergency_expert'
  AND r.relation_kind = 'CATEGORY_ENTITY'
  AND r.relation_meta->>'edgeAction' = 'write'
  AND NOT EXISTS (
      SELECT 1
      FROM dm_data_tab_column_relation own
      WHERE own.deleted = false
        AND own.layout_id = r.layout_id
        AND own.relation_kind = 'CATEGORY_ENTITY'
        AND own.relation_meta->>'edgeAction' = 'filter'
        AND own.from_column_identity = r.to_column_identity
        AND own.to_column_identity = r.from_column_identity
  );
