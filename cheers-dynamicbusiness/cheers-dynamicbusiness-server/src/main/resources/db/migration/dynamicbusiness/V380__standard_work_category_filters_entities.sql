-- 标准作业的数据页：分类栏直接筛实体栏。
-- 点左侧大类时，实体栏只列出已经用标准分类关联挂在这一类上的作业。
-- 不另写一套关联。作业和大类的关联行已在 dynamic_entity_category_relation。

INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
    entity_type_code, edge_id, from_column_identity, to_column_identity,
    relation_kind, from_type_code, to_type_code, relation_meta,
    creator, updater, deleted, tenant_id, layout_id)
SELECT src.entity_type_code, src.edge_id, src.from_column_identity, src.to_column_identity,
       'CATEGORY_ENTITY', src.entity_type_code, src.entity_type_code,
       '{"edgeAction": "filter", "enabledInteractions": []}'::jsonb,
       'V380', 'V380', false, src.tenant_id, src.layout_id
FROM (
    VALUES
        (1::bigint, 701::bigint, 'edge-standard-work-cat-entity-filter',
         'CATEGORY:category:tab-15d4e891', 'ENTITY:tab-b2eeb736', 'standard_work'),
        (123::bigint, 703::bigint, 'edge-standard-work-cat-entity-filter',
         'CATEGORY:category:tab-category-1', 'ENTITY:tab-7a1196', 'standard_work')
) AS src(tenant_id, layout_id, edge_id, from_column_identity, to_column_identity, entity_type_code)
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dm_data_tab_column_relation own
    WHERE own.tenant_id = src.tenant_id
      AND own.layout_id = src.layout_id
      AND own.deleted = false
      AND own.relation_kind = 'CATEGORY_ENTITY'
      AND own.from_column_identity = src.from_column_identity
      AND own.to_column_identity = src.to_column_identity
      AND own.relation_meta->>'edgeAction' = 'filter'
);
