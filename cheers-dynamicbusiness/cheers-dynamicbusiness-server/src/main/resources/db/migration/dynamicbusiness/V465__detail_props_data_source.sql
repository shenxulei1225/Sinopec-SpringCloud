-- 外部施工单位、单位资质的详情栏配置创建时没写目录。
-- 配置窗口靠这份目录去读多选引用和对方的列。没写就列不出可勾的列。
-- 只补这两行已经绑在详情栏上的配置，不改标题和页签。

UPDATE platformresource.pr_component_props AS props
SET data_source = json_build_object(
        'businessCategory', 'dynamic',
        'entityTypeCode', type.code,
        'dataKind', 'entity'
    )::text,
    updater = 'V465',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dm_data_tab_layout AS row
JOIN dynamicbusiness.dynamic_entity_type AS type
  ON type.data_layout_id = row.layout_id
 AND type.tenant_id = row.tenant_id
 AND type.deleted = false
WHERE props.deleted = false
  AND props.data_source IS NULL
  AND props.component_code = 'entity-detail'
  AND props.name LIKE 'v459-%'
  AND row.deleted = false
  AND row.column_kind = 'DETAIL'
  AND row.props_id = props.id
  AND type.code IN ('unit_qualification', 'external_contractor');
