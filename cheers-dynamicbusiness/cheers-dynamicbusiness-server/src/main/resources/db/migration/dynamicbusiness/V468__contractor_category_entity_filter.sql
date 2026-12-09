-- 外部施工单位：单位是拖进分类的，点分类却只按型号收窄。
-- 这些分类下没有型号，单位挂在分类—实体关联上，列表因此是空的。
-- 补一条分类→实体的筛选。没点分类时列表仍看全部单位。

INSERT INTO dm_data_tab_column_relation (
    entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
    from_type_code, to_type_code, relation_meta, creator, tenant_id, layout_id, deleted
)
SELECT
    r.entity_type_code,
    'edge-v468-ce-filter-' || r.layout_id::text,
    r.to_column_identity,
    r.from_column_identity,
    'CATEGORY_ENTITY',
    r.to_type_code,
    r.from_type_code,
    '{"edgeAction":"filter","enabledInteractions":["filterEmptySkip"]}'::jsonb,
    'V468',
    r.tenant_id,
    r.layout_id,
    false
FROM dm_data_tab_column_relation r
WHERE r.deleted = false
  AND r.entity_type_code = 'external_contractor'
  AND r.relation_kind = 'CATEGORY_ENTITY'
  AND r.relation_meta->>'edgeAction' = 'write'
  AND NOT EXISTS (
      SELECT 1
      FROM dm_data_tab_column_relation own
      WHERE own.deleted = false
        AND own.layout_id = r.layout_id
        AND own.tenant_id = r.tenant_id
        AND own.relation_kind = 'CATEGORY_ENTITY'
        AND own.relation_meta->>'edgeAction' = 'filter'
        AND own.from_column_identity = r.to_column_identity
        AND own.to_column_identity = r.from_column_identity
  );
