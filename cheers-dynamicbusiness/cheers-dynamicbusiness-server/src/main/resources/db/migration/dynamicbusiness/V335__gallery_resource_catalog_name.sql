-- 智慧管廊（租户 123）的应急资源目录是武汉管廊这座管廊设施里的应急资源，名称改为「管廊内应急资源」。
-- 目录名称、分类树根节点、这本目录页面布局各栏的标题一起改。只改原来叫「应急资源」「站内应急资源」的。
-- 智慧巡检（租户 1）仍叫「站内应急资源」，不动。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.dynamic_entity_type
SET name = '管廊内应急资源', updater = 'V335', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND tenant_id = 123 AND code = 'emergency_resource'
  AND name IN ('应急资源', '站内应急资源');

UPDATE dynamicbusiness.dynamic_category
SET name = '管廊内应急资源', updater = 'V335', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND tenant_id = 123 AND category_type_code = 'emergency_resource'
  AND code = 'emergency_resource_root' AND name IN ('应急资源', '站内应急资源');

UPDATE dynamicbusiness.dm_data_tab_layout
SET column_meta = jsonb_set(column_meta, '{label}', '"管廊内应急资源"'),
    updater = 'V335', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND tenant_id = 123 AND entity_type_code = 'emergency_resource'
  AND column_meta ->> 'label' IN ('应急资源', '站内应急资源');
