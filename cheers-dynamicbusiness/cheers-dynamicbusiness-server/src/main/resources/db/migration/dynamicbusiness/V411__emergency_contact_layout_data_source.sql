-- 紧急通讯录的页面是从站内应急资源抄来的。
-- 栏上的目录名已经改成紧急通讯录，组件的数据来源仍指向站内应急资源。
-- 只改通讯录这几栏的数据来源。站内应急资源自己的页面不动。

UPDATE platformresource.pr_component_props
SET data_source = replace(
        data_source,
        '"entityTypeCode":"emergency_resource"',
        '"entityTypeCode":"emergency_contact"'),
    updater = 'V411',
    update_time = CURRENT_TIMESTAMP
WHERE id IN (
    SELECT props_id
    FROM dynamicbusiness.dm_data_tab_layout
    WHERE deleted = false
      AND entity_type_code = 'emergency_contact'
      AND props_id IS NOT NULL
)
  AND data_source LIKE '%"entityTypeCode":"emergency_resource"%';
