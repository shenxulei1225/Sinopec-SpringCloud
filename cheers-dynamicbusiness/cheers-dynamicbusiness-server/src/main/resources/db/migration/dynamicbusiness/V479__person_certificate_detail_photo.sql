-- 资质证书打开后要和单位资质一样看到证书扫描件。
-- 管什么：给资质证书这本目录的详情栏挂上详情，并把证书列表连到这个详情。
-- 不管什么：不改已经画好的单位资质连线。不改列表上勾过的列。不改扫描件里已经存的照片。
-- 禁止：在页面代码里写死这张图。打开页面时不再补连线。

INSERT INTO platformresource.pr_component_props (
    is_template, component_code, schema_version, data_source, props, name, status, deleted, tenant_id, creator, updater
)
SELECT
    true,
    'entity-detail',
    'entity-detail@1',
    '{"businessCategory":"dynamic","entityTypeCode":"person_certificate","dataKind":"entity"}',
    '{"title":{"title":"","showTitle":true,"titleOnOwnRow":false},"showStatusAfterTitle":false,"titleAfterFields":[],"detailTabFields":[],"refDisplayColumns":{}}',
    'v479-person_certificate-' || layout.layout_row_id,
    1,
    false,
    layout.tenant_id,
    'V479',
    'V479'
FROM (
    SELECT row.id AS layout_row_id, row.tenant_id
    FROM dynamicbusiness.dm_data_tab_layout AS row
    JOIN dynamicbusiness.dynamic_entity_type AS type
      ON type.data_layout_id = row.layout_id
     AND type.tenant_id = row.tenant_id
     AND type.deleted = false
    WHERE row.deleted = false
      AND row.column_kind = 'DETAIL'
      AND row.props_id IS NULL
      AND type.code = 'person_certificate'
) AS layout
WHERE NOT EXISTS (
    SELECT 1
    FROM platformresource.pr_component_props AS existing
    WHERE existing.deleted = false
      AND existing.name = 'v479-person_certificate-' || layout.layout_row_id
);

UPDATE dynamicbusiness.dm_data_tab_layout AS row
SET props_id = props.id,
    updater = 'V479',
    update_time = CURRENT_TIMESTAMP
FROM platformresource.pr_component_props AS props
JOIN dynamicbusiness.dynamic_entity_type AS type
  ON type.deleted = false
 AND type.code = 'person_certificate'
WHERE row.deleted = false
  AND row.column_kind = 'DETAIL'
  AND row.props_id IS NULL
  AND type.data_layout_id = row.layout_id
  AND type.tenant_id = row.tenant_id
  AND props.deleted = false
  AND props.name = 'v479-person_certificate-' || row.id;

INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
    entity_type_code, edge_id, from_column_identity, to_column_identity, relation_kind,
    from_type_code, to_type_code, relation_meta, creator, updater, tenant_id, layout_id
)
SELECT
    'person_certificate',
    'edge-v479-person-cert-' || detail.tenant_id,
    'ENTITY:' || entity.tab_id,
    'DETAIL:' || detail.tab_id,
    'ENTITY_DETAIL',
    'person_certificate',
    'person_certificate',
    '{"edgeAction":"detail_follow","enabledInteractions":[]}'::jsonb,
    'V479',
    'V479',
    detail.tenant_id,
    detail.layout_id
FROM dynamicbusiness.dm_data_tab_layout AS detail
JOIN dynamicbusiness.dynamic_entity_type AS type
  ON type.data_layout_id = detail.layout_id
 AND type.tenant_id = detail.tenant_id
 AND type.deleted = false
 AND type.code = 'person_certificate'
JOIN dynamicbusiness.dm_data_tab_layout AS entity
  ON entity.layout_id = detail.layout_id
 AND entity.tenant_id = detail.tenant_id
 AND entity.deleted = false
 AND entity.column_kind = 'ENTITY'
WHERE detail.deleted = false
  AND detail.column_kind = 'DETAIL'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dm_data_tab_column_relation AS existing
      WHERE existing.deleted = false
        AND existing.layout_id = detail.layout_id
        AND existing.relation_kind = 'ENTITY_DETAIL'
  );
