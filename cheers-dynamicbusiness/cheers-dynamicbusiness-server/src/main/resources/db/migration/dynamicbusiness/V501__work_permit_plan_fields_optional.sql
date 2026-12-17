-- 作业方案在工作安全分析、抢修方案、许可状态和许可证类型之前保存。
-- 管什么：这四项在作业许可上改为可以先空着，编制人才能把组织与分工写进去。
-- 不管什么：不填写这四项的内容。不改后面步骤自己的校验。
-- 所属场站仍然必填。打开页面不补这四项。
SET search_path TO dynamicbusiness;

UPDATE dynamic_entity_type_base_field
SET required = false,
    updater = 'flyway-v501',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'work_permit'
  AND field_code IN ('jsa_steps', 'scheme_id', 'permit_status', 'permit_type_id')
  AND required = true;
