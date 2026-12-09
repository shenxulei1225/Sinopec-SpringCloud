-- 施工人员留在单位详情正文，按多选引用展开成表。
-- 管什么：不再把这一格放进页签。页签里只能看到名称。
-- 不管什么：不改持有资质页签。不在单位上另存人员编号。
-- 禁止：按字段名在页面里写死怎么展开。

UPDATE platformresource.pr_component_props AS props
SET props = jsonb_set(
        props.props::jsonb,
        '{detailTabFields}',
        '["held_qualifications"]'::jsonb
    )::text,
    updater = 'V461',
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
