-- 单位资质：每种证只在自己的型号上出现自己的等级栏。
-- 管什么：详情、新建、修改不再把别的证的等级、许可类别、业务种类画到这一张证上。
-- 不管什么：不改等级选项，不改已经分配到型号上的那一栏。
-- 禁止：打开页面时再补字段。

UPDATE dynamicbusiness.dynamic_field
SET name = CASE code
        WHEN 'uq_grade_12' THEN '专业承包等级'
        WHEN 'uq_grade_petro' THEN '施工总承包等级'
        WHEN 'uq_grade_design' THEN '工程设计等级'
        WHEN 'uq_grade_design_ab' THEN '设计专项等级'
        WHEN 'uq_grade_power' THEN '承装承修承试等级'
        WHEN 'uq_grade_secret' THEN '涉密资质等级'
        ELSE name
    END,
    updater = 'V456',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code IN (
      'uq_grade_12', 'uq_grade_petro', 'uq_grade_design', 'uq_grade_design_ab',
      'uq_grade_power', 'uq_grade_secret'
  );

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET field_name = CASE field_code
        WHEN 'uq_grade_12' THEN '专业承包等级'
        WHEN 'uq_grade_petro' THEN '施工总承包等级'
        WHEN 'uq_grade_design' THEN '工程设计等级'
        WHEN 'uq_grade_design_ab' THEN '设计专项等级'
        WHEN 'uq_grade_power' THEN '承装承修承试等级'
        WHEN 'uq_grade_secret' THEN '涉密资质等级'
        ELSE field_name
    END,
    type_config = COALESCE(type_config, '{}'::jsonb) || jsonb_build_object(
        'createVisible', false,
        'editVisible', false,
        'detailVisible', false
    ),
    updater = 'V456',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'unit_qualification'
  AND field_code IN (
      'uq_grade_12', 'uq_grade_petro', 'uq_grade_design', 'uq_grade_design_ab',
      'uq_grade_power', 'uq_grade_cs', 'uq_grade_secret',
      'uq_power_class', 'uq_secret_business'
  );
