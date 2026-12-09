-- 人员配置里的部门编号是普通编号，用来对上这个单位的部门。
-- V441 按字段码 department_id 接到了字段库里已有的「所属部门」引用上。
-- 那条引用还被别的型号使用，这里只卸掉人员配置型号上的这一条分配。
-- 不改共享字段的类型。部门编号仍写在本表的 department_id 列，列的类型登记仍是字符串。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.dynamic_model_field_assignment AS assignment
SET deleted = true,
    updater = 'V442',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_field AS field
WHERE assignment.field_id = field.id
  AND assignment.model_code = 'MODEL-emergency-command-roster'
  AND assignment.field_code = 'department_id'
  AND assignment.deleted = false
  AND field.type = 'ENTITY_REF';
