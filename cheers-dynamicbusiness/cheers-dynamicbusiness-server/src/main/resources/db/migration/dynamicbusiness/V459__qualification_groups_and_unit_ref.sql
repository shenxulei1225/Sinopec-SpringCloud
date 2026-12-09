-- 单位资质按行业分类，并在单位详情用引用页签列出这家单位的证。
-- 管什么：左侧分成施工总承包、专业承包、工程设计、安全生产许可、电力业务许可、信息系统集成。单位详情页签「持有资质」按证书上的所属单位列出。单位资质详情关掉启用。
-- 不管什么：不把证书编号再抄到单位上。不改许可核对。不改人员资质的分类。
-- 禁止：打开页面时补分类或补引用。

SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, options, provider_code, status, source, governance_status,
    creator, tenant_id
)
SELECT 'held_qualifications', '持有资质', 'ENTITY_REF_MULTI',
       '{"incoming":true,"targetEntityTypeCode":"unit_qualification"}',
       'dynamic-entity:unit_qualification', 1, 'BASE', 'COMPANY', 'V459', tenant.id
FROM (SELECT DISTINCT tenant_id AS id FROM dynamic_entity_type
      WHERE code = 'external_contractor' AND deleted = false) AS tenant
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field existing
    WHERE existing.tenant_id = tenant.id AND existing.code = 'held_qualifications' AND existing.deleted = false
);

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, sort_order, status,
    creator, tenant_id, library_field_id, is_searchable, is_filterable, is_sortable
)
SELECT 'external_contractor', 'held_qualifications', '持有资质', 'REF_Multi', false, 80, 1,
       'V459', field.tenant_id, field.id, false, false, false
FROM dynamic_field field
WHERE field.code = 'held_qualifications' AND field.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_type_base_field existing
      WHERE existing.tenant_id = field.tenant_id
        AND existing.entity_type_code = 'external_contractor'
        AND existing.field_code = 'held_qualifications'
        AND existing.deleted = false
  );

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, required, sort, creator, tenant_id, model_code, field_code,
    create_visible, edit_visible, detail_visible, field_source
)
SELECT model.id, field.id, false, 80, 'V459', model.tenant_id, model.code, field.code,
       false, false, true, 'BASE'
FROM dynamic_model model
JOIN dynamic_field field
  ON field.tenant_id = model.tenant_id AND field.code = 'held_qualifications' AND field.deleted = false
WHERE model.deleted = false AND model.code = 'MODEL-external-contractor'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment existing
      WHERE existing.tenant_id = model.tenant_id
        AND existing.model_code = model.code
        AND existing.field_code = field.code
        AND existing.deleted = false
  );

INSERT INTO dynamic_category (
    parent_id, name, code, category_type_code, tree_path, level, sort, status, parent_code, tenant_id, creator
)
SELECT root.id, grp.name, grp.code, 'unit_qualification', root.tree_path, 2, grp.sort, 1, root.code, root.tenant_id, 'V459'
FROM dynamic_category root
JOIN (VALUES
    ('uq-group-general', '施工总承包', 1),
    ('uq-group-specialty', '专业承包', 2),
    ('uq-group-design', '工程设计', 3),
    ('uq-group-safety', '安全生产许可', 4),
    ('uq-group-power', '电力业务许可', 5),
    ('uq-group-info', '信息系统集成', 6)
) AS grp(code, name, sort) ON true
WHERE root.code = 'unit_qualification_root' AND root.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_category existing
      WHERE existing.tenant_id = root.tenant_id AND existing.code = grp.code AND existing.deleted = false
  );

UPDATE dynamic_category AS grp
SET tree_path = root.tree_path || grp.id || '/',
    parent_id = root.id,
    parent_code = root.code,
    level = 2
FROM dynamic_category AS root
WHERE grp.deleted = false
  AND root.deleted = false
  AND root.tenant_id = grp.tenant_id
  AND root.code = 'unit_qualification_root'
  AND grp.code IN (
      'uq-group-general', 'uq-group-specialty', 'uq-group-design',
      'uq-group-safety', 'uq-group-power', 'uq-group-info'
  );

UPDATE dynamic_category AS child
SET parent_id = grp.id,
    parent_code = grp.code,
    level = 3,
    tree_path = grp.tree_path || child.id || '/'
FROM dynamic_category AS grp
JOIN (VALUES
    ('uq-group-general', 'uq-petro-general'),
    ('uq-group-specialty', 'uq-elec-intelligent'),
    ('uq-group-specialty', 'uq-mech-install'),
    ('uq-group-specialty', 'uq-fire-facility'),
    ('uq-group-specialty', 'uq-anticorrosion'),
    ('uq-group-specialty', 'uq-power-transmission'),
    ('uq-group-design', 'uq-design-chemical'),
    ('uq-group-design', 'uq-design-oilgas'),
    ('uq-group-design', 'uq-design-power'),
    ('uq-group-design', 'uq-design-intelligent'),
    ('uq-group-safety', 'uq-safety-license'),
    ('uq-group-power', 'uq-power-license'),
    ('uq-group-info', 'uq-cs'),
    ('uq-group-info', 'uq-secret-integration')
) AS link(group_code, child_code) ON grp.code = link.group_code
WHERE child.deleted = false
  AND grp.deleted = false
  AND child.tenant_id = grp.tenant_id
  AND child.code = link.child_code;

INSERT INTO platformresource.pr_component_props (
    is_template, component_code, schema_version, props, name, status, deleted, tenant_id, creator
)
SELECT false, 'entity-detail', 'entity-detail@1',
       CASE layout.catalog
           WHEN 'unit_qualification' THEN '{"title":{"title":"","showTitle":true,"titleOnOwnRow":false},"showStatusAfterTitle":false}'
           ELSE '{"title":{"title":"","showTitle":true,"titleOnOwnRow":false},"detailTabFields":["held_qualifications"]}'
       END,
       'v459-' || layout.catalog || '-' || layout.layout_row_id,
       1, false, layout.tenant_id, 'V459'
FROM (
    SELECT row.id AS layout_row_id, row.tenant_id, type.code AS catalog
    FROM dm_data_tab_layout row
    JOIN dynamic_entity_type type
      ON type.data_layout_id = row.layout_id AND type.tenant_id = row.tenant_id AND type.deleted = false
    WHERE row.deleted = false AND row.column_kind = 'DETAIL' AND row.props_id IS NULL
      AND type.code IN ('unit_qualification', 'external_contractor')
) AS layout
WHERE NOT EXISTS (
    SELECT 1 FROM platformresource.pr_component_props existing
    WHERE existing.name = 'v459-' || layout.catalog || '-' || layout.layout_row_id AND existing.deleted = false
);

UPDATE dm_data_tab_layout AS row
SET props_id = props.id, updater = 'V459', update_time = CURRENT_TIMESTAMP
FROM platformresource.pr_component_props AS props
JOIN dynamic_entity_type AS type ON true
WHERE row.deleted = false
  AND row.column_kind = 'DETAIL'
  AND row.props_id IS NULL
  AND type.deleted = false
  AND type.data_layout_id = row.layout_id
  AND type.tenant_id = row.tenant_id
  AND type.code IN ('unit_qualification', 'external_contractor')
  AND props.deleted = false
  AND props.name = 'v459-' || type.code || '-' || row.id;
