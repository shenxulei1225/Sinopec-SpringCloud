-- 数据页名单表头读的是能力投影里的列名，不直接读字段当前名称。
-- 字段名称早已改为专业领域、技术职称、现或原工作单位、联系电话，投影和表单仍是旧列名。

SET search_path TO dynamicbusiness;

UPDATE capability_component_projection
SET component_interface = replace(replace(replace(replace(
        component_interface::text,
        '"label": "岗位"', '"label": "专业领域"'),
        '"label": "职务"', '"label": "技术职称"'),
        '"label": "所在单位"', '"label": "现或原工作单位"'),
        '"label": "手机"', '"label": "联系电话"')::jsonb,
    version = version + 1,
    updater = 'V410',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'emergency_expert'
  AND component_interface::text LIKE '%"label": "岗位"%';

UPDATE model_crud_form_definition
SET crud_form_fields = replace(replace(replace(replace(replace(replace(replace(replace(
        crud_form_fields::text,
        '"label": "岗位"', '"label": "专业领域"'),
        '"fieldName": "岗位"', '"fieldName": "专业领域"'),
        '"label": "职务"', '"label": "技术职称"'),
        '"fieldName": "职务"', '"fieldName": "技术职称"'),
        '"label": "所在单位"', '"label": "现或原工作单位"'),
        '"fieldName": "所在单位"', '"fieldName": "现或原工作单位"'),
        '"label": "手机"', '"label": "联系电话"'),
        '"fieldName": "手机"', '"fieldName": "联系电话"')::jsonb,
    version = version + 1,
    updater = 'V410',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'emergency_expert'
  AND crud_form_fields::text LIKE '%"label": "岗位"%';
