-- 单位资质里只属于某几种证的栏，从这本目录的基础字段挪回对应型号的扩展字段。
-- 管什么：基础字段只留每种证都有的栏。等级、许可类别、业务种类、业务范围、许可范围仍挂在原来的型号上。
-- 已经写在专用列里的值先抄进扩展字段，再按删除基础字段的做法废弃那一列。
-- 不管什么：不改字段编码，不卸型号上的分配，不改每种证自己的选项。
-- 禁止：打开页面时再补字段，也不在读的时候把这些栏算回基础字段。

DO $$
DECLARE
    rec record;
    col text;
    cols text[] := ARRAY[
        'uq_grade_12', 'uq_grade_petro', 'uq_grade_design', 'uq_grade_design_ab',
        'uq_grade_power', 'uq_power_class', 'uq_grade_cs', 'uq_grade_secret',
        'uq_secret_business', 'uq_business_scope', 'uq_license_scope'
    ];
BEGIN
    FOR rec IN
        SELECT table_name
        FROM information_schema.tables
        WHERE table_schema = 'dynamicbusiness'
          AND table_name LIKE 'ent_unit_qualification_t%'
    LOOP
        FOREACH col IN ARRAY cols LOOP
            IF EXISTS (
                SELECT 1 FROM information_schema.columns
                WHERE table_schema = 'dynamicbusiness'
                  AND table_name = rec.table_name
                  AND column_name = col
            ) THEN
                EXECUTE format(
                    'UPDATE dynamicbusiness.%I
                        SET custom_fields = COALESCE(custom_fields, ''{}''::jsonb)
                            || jsonb_strip_nulls(jsonb_build_object(%L, %I::text))
                      WHERE %I IS NOT NULL',
                    rec.table_name, col, col, col
                );
                IF NOT EXISTS (
                    SELECT 1 FROM information_schema.columns
                    WHERE table_schema = 'dynamicbusiness'
                      AND table_name = rec.table_name
                      AND column_name = '_deprecated_' || col
                ) THEN
                    EXECUTE format(
                        'ALTER TABLE dynamicbusiness.%I RENAME COLUMN %I TO %I',
                        rec.table_name, col, '_deprecated_' || col
                    );
                END IF;
            END IF;
        END LOOP;
    END LOOP;
END $$;

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET deleted = true,
    updater = 'V470',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'unit_qualification'
  AND field_code IN (
      'uq_grade_12', 'uq_grade_petro', 'uq_grade_design', 'uq_grade_design_ab',
      'uq_grade_power', 'uq_power_class', 'uq_grade_cs', 'uq_grade_secret',
      'uq_secret_business', 'uq_business_scope', 'uq_license_scope'
  );

UPDATE dynamicbusiness.dynamic_model_field_assignment AS assignment
SET field_source = 'CUSTOM',
    updater = 'V470',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model AS model
WHERE model.id = assignment.model_id
  AND model.deleted = false
  AND model.entity_type_code = 'unit_qualification'
  AND assignment.deleted = false
  AND assignment.field_code IN (
      'uq_grade_12', 'uq_grade_petro', 'uq_grade_design', 'uq_grade_design_ab',
      'uq_grade_power', 'uq_power_class', 'uq_grade_cs', 'uq_grade_secret',
      'uq_secret_business', 'uq_business_scope', 'uq_license_scope'
  );
