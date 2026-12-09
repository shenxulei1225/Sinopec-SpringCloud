-- 人员资质和单位资质保存时必须带证书扫描件。
-- 管什么：两本目录的证书扫描件改为必填，新建和修改的保存规则拒绝空扫描件。
-- 不管什么：不给已经登记的证书补造扫描文件。不改许可核对。
-- 禁止：打开页面时上传或写入扫描件。

SET search_path TO dynamicbusiness;

UPDATE dynamic_field
SET name = '证书扫描件',
    updater = 'V458',
    update_time = CURRENT_TIMESTAMP
WHERE code = 'certificate_attachment'
  AND deleted = false
  AND name IS DISTINCT FROM '证书扫描件';

UPDATE dynamic_entity_type_base_field
SET required = true,
    field_name = '证书扫描件',
    updater = 'V458',
    update_time = CURRENT_TIMESTAMP
WHERE field_code = 'certificate_attachment'
  AND entity_type_code IN ('person_certificate', 'unit_qualification')
  AND deleted = false
  AND (required IS DISTINCT FROM true OR field_name IS DISTINCT FROM '证书扫描件');

UPDATE dynamic_model_field_assignment AS assignment
SET required = true,
    create_visible = true,
    edit_visible = true,
    detail_visible = true,
    updater = 'V458',
    update_time = CURRENT_TIMESTAMP
FROM dynamic_model AS model
WHERE assignment.tenant_id = model.tenant_id
  AND assignment.model_code = model.code
  AND assignment.deleted = false
  AND model.deleted = false
  AND assignment.field_code = 'certificate_attachment'
  AND model.entity_type_code IN ('person_certificate', 'unit_qualification')
  AND assignment.required IS DISTINCT FROM true;

UPDATE dynamic_operation AS operation
SET criteria = operation.criteria || '[{"rule":"required","field":"certificate_attachment","message":"请上传证书扫描件"}]'::jsonb,
    updater = 'V458',
    update_time = CURRENT_TIMESTAMP
WHERE operation.deleted = false
  AND operation.entity_type_code IN ('person_certificate', 'unit_qualification')
  AND operation.operation_code IN ('create', 'update')
  AND NOT EXISTS (
      SELECT 1
      FROM jsonb_array_elements(operation.criteria) AS item
      WHERE item->>'rule' = 'required'
        AND item->>'field' = 'certificate_attachment'
  );
