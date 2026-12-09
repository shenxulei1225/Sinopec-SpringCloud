-- 单位详情增加「施工人员」页签。
-- 管什么：点开一家外部施工单位，按人员上的所属单位列出这个单位的人。
-- 不管什么：不把人员编号再抄到单位上。不改单位资质已经按所属单位列出的页签。
-- 禁止：打开页面时补人员或补引用。

SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, options, provider_code, status, source, governance_status,
    creator, tenant_id
)
SELECT 'unit_personnel', '施工人员', 'ENTITY_REF_MULTI',
       '{"incoming":true,"targetEntityTypeCode":"external_worker"}',
       'dynamic-entity:external_worker', 1, 'BASE', 'COMPANY', 'V460', tenant.id
FROM (SELECT DISTINCT tenant_id AS id FROM dynamic_entity_type
      WHERE code = 'external_contractor' AND deleted = false) AS tenant
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field existing
    WHERE existing.tenant_id = tenant.id AND existing.code = 'unit_personnel' AND existing.deleted = false
);

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, sort_order, status,
    creator, tenant_id, library_field_id, is_searchable, is_filterable, is_sortable
)
SELECT 'external_contractor', 'unit_personnel', '施工人员', 'REF_Multi', false, 81, 1,
       'V460', field.tenant_id, field.id, false, false, false
FROM dynamic_field field
WHERE field.code = 'unit_personnel' AND field.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_type_base_field existing
      WHERE existing.tenant_id = field.tenant_id
        AND existing.entity_type_code = 'external_contractor'
        AND existing.field_code = 'unit_personnel'
        AND existing.deleted = false
  );

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, required, sort, creator, tenant_id, model_code, field_code,
    create_visible, edit_visible, detail_visible, field_source
)
SELECT model.id, field.id, false, 81, 'V460', model.tenant_id, model.code, field.code,
       false, false, true, 'BASE'
FROM dynamic_model model
JOIN dynamic_field field
  ON field.tenant_id = model.tenant_id AND field.code = 'unit_personnel' AND field.deleted = false
WHERE model.deleted = false AND model.code = 'MODEL-external-contractor'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment existing
      WHERE existing.tenant_id = model.tenant_id
        AND existing.model_code = model.code
        AND existing.field_code = field.code
        AND existing.deleted = false
  );

UPDATE platformresource.pr_component_props AS props
SET props = jsonb_set(
        props.props::jsonb,
        '{detailTabFields}',
        '["held_qualifications","unit_personnel"]'::jsonb
    )::text,
    updater = 'V460',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dm_data_tab_layout AS row
JOIN dynamicbusiness.dynamic_entity_type AS type
  ON type.data_layout_id = row.layout_id
 AND type.tenant_id = row.tenant_id
 AND type.deleted = false
WHERE row.deleted = false
  AND row.column_kind = 'DETAIL'
  AND row.props_id = props.id
  AND type.code = 'external_contractor'
  AND props.deleted = false;
