-- 外部施工单位详情按营业执照的阅读顺序排。
-- 管什么：先统一社会信用代码和法定代表人，再经济类型和住所，然后联系人和联系电话，申请账号放最后。
-- 施工人员表按花名册排：姓名、证件号、工种、联系电话、所属单位，状态放最后。
-- 不管什么：不改字段内容，不改持有资质的列。
-- 禁止：打开页面时再重排。

UPDATE dynamicbusiness.dynamic_model_field_assignment AS assignment
SET sort = CASE assignment.field_code
        WHEN 'credit_code' THEN 1
        WHEN 'legal_representative' THEN 2
        WHEN 'economic_type' THEN 3
        WHEN 'registered_address' THEN 4
        WHEN 'unit_contact' THEN 5
        WHEN 'contact_phone' THEN 6
        WHEN 'apply_user_id' THEN 7
        ELSE assignment.sort
    END,
    updater = 'V469',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model AS model
WHERE model.id = assignment.model_id
  AND model.deleted = false
  AND model.entity_type_code = 'external_contractor'
  AND assignment.deleted = false
  AND assignment.field_code IN (
      'credit_code', 'legal_representative', 'economic_type', 'registered_address',
      'unit_contact', 'contact_phone', 'apply_user_id'
  );

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET sort_order = CASE field_code
        WHEN 'credit_code' THEN 1
        WHEN 'legal_representative' THEN 2
        WHEN 'economic_type' THEN 3
        WHEN 'registered_address' THEN 4
        WHEN 'unit_contact' THEN 5
        WHEN 'contact_phone' THEN 6
        WHEN 'apply_user_id' THEN 7
        ELSE sort_order
    END,
    updater = 'V469',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'external_contractor'
  AND field_code IN (
      'credit_code', 'legal_representative', 'economic_type', 'registered_address',
      'unit_contact', 'contact_phone', 'apply_user_id'
  );

UPDATE platformresource.pr_component_props
SET props = jsonb_set(
        props::jsonb,
        '{refDisplayColumns,unit_personnel}',
        '["name","id_document_no","trade","contact_phone","contractor_unit_id","status"]'::jsonb
    )::text,
    updater = 'V469',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND props::jsonb -> 'refDisplayColumns' ? 'unit_personnel';
