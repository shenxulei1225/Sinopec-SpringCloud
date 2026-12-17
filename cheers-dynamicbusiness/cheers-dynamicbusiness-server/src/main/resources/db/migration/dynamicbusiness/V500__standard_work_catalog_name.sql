-- 这本目录的名称改为标准作业规程。目录注册编码仍是 standard_work。
-- 不改规程记录，不改步骤，不新增目录。

UPDATE dynamicbusiness.dynamic_entity_type
SET name = '标准作业规程', alias = '标准作业规程', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND code = 'standard_work';

UPDATE dynamicbusiness.tenant_portal_menu
SET title = '标准作业规程', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND page_code = 'work-standard-work';
