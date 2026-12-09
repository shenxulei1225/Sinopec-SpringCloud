-- 外部施工单位、单位资质的详情栏配置写在 props 里，但被记成了实例行，又没有模板。
-- 配置窗口因此打不开，已写的页签也读不到。
-- 这一行就是这一页自己的详情栏配置，改回模板行。不另造一份模板，不改里面已经勾的页签。

UPDATE platformresource.pr_component_props
SET is_template = true,
    updater = 'V464',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND component_code = 'entity-detail'
  AND is_template = false
  AND template_id IS NULL
  AND name LIKE 'v459-%';
