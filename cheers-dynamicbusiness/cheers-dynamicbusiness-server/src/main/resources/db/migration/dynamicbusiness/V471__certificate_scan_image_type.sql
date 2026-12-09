-- 证书扫描件是照片。字段类型改为图片，页面按类型用照片控件。
-- 图片不能进搜索、筛选和列表头排序。

UPDATE dynamic_field
SET type = 'IMAGE',
    updater = 'V471',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'certificate_attachment'
  AND type IS DISTINCT FROM 'IMAGE';

UPDATE dynamic_entity_type_base_field
SET data_type = 'IMAGE',
    is_searchable = false,
    is_filterable = false,
    is_sortable = false,
    updater = 'V471',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'certificate_attachment'
  AND (
      data_type IS DISTINCT FROM 'IMAGE'
      OR is_searchable IS DISTINCT FROM false
      OR is_filterable IS DISTINCT FROM false
      OR is_sortable IS DISTINCT FROM false
  );

UPDATE dynamic_model_field_assignment
SET is_searchable = false,
    is_filterable = false,
    is_sortable = false,
    updater = 'V471',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'certificate_attachment'
  AND (
      is_searchable IS DISTINCT FROM false
      OR is_filterable IS DISTINCT FROM false
      OR is_sortable IS DISTINCT FROM false
  );
