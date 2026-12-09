-- 证书的有效期用开始、结束两个日期，名字叫有效期开始、有效期结束。
-- 管什么：改这两个日期的名称和顺序。去掉业务范围。等级排在证书名称后面。证书扫描件排在最后。
-- 不管什么：不改日期列本身。过期检查仍读有效期结束这一列。不改许可范围、许可类别、业务种类。
-- 禁止：打开页面时再把业务范围加回去，也不要把日期改回到期日或有效期起。

UPDATE dynamicbusiness.dynamic_field
SET name = '有效期开始',
    description = '有效期开始',
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'certificate_valid_from';

UPDATE dynamicbusiness.dynamic_field
SET name = '有效期结束',
    description = '有效期结束',
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'certificate_valid_until';

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET field_name = '有效期开始',
    sort_order = CASE
        WHEN entity_type_code = 'unit_qualification' THEN 6
        ELSE 16
    END,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'certificate_valid_from'
  AND entity_type_code IN ('unit_qualification', 'person_certificate');

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET field_name = '有效期结束',
    sort_order = CASE
        WHEN entity_type_code = 'unit_qualification' THEN 7
        ELSE 17
    END,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'certificate_valid_until'
  AND entity_type_code IN ('unit_qualification', 'person_certificate');

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET sort_order = CASE field_code
        WHEN 'contractor_unit_id' THEN 2
        WHEN 'certificate_no' THEN 3
        WHEN 'certificate_issuer' THEN 4
        WHEN 'certificate_issued_on' THEN 5
        WHEN 'certificate_attachment' THEN 90
        ELSE sort_order
    END,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'unit_qualification'
  AND field_code IN (
      'contractor_unit_id', 'certificate_no', 'certificate_issuer',
      'certificate_issued_on', 'certificate_attachment'
  );

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET sort_order = 99,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'person_certificate'
  AND field_code = 'certificate_attachment';

UPDATE dynamicbusiness.dynamic_model_field_assignment AS assign
SET sort = CASE assign.field_code
        WHEN 'uq_grade_12' THEN 1
        WHEN 'uq_grade_petro' THEN 1
        WHEN 'uq_grade_design' THEN 1
        WHEN 'uq_grade_design_ab' THEN 1
        WHEN 'uq_grade_power' THEN 1
        WHEN 'uq_grade_cs' THEN 1
        WHEN 'uq_grade_secret' THEN 1
        WHEN 'contractor_unit_id' THEN 2
        WHEN 'certificate_no' THEN 3
        WHEN 'certificate_issuer' THEN 4
        WHEN 'certificate_issued_on' THEN 5
        WHEN 'certificate_valid_from' THEN 6
        WHEN 'certificate_valid_until' THEN 7
        WHEN 'uq_power_class' THEN 20
        WHEN 'uq_secret_business' THEN 20
        WHEN 'uq_license_scope' THEN 20
        WHEN 'certificate_attachment' THEN 90
        ELSE assign.sort
    END,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE assign.deleted = false
  AND EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_model model
      WHERE model.deleted = false
        AND model.tenant_id = assign.tenant_id
        AND model.code = assign.model_code
        AND model.entity_type_code = 'unit_qualification'
  );

UPDATE dynamicbusiness.dynamic_model_field_assignment AS assign
SET sort = CASE assign.field_code
        WHEN 'certificate_valid_from' THEN 16
        WHEN 'certificate_valid_until' THEN 17
        WHEN 'certificate_attachment' THEN 99
        ELSE assign.sort
    END,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE assign.deleted = false
  AND assign.field_code IN ('certificate_valid_from', 'certificate_valid_until', 'certificate_attachment')
  AND EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_model model
      WHERE model.deleted = false
        AND model.tenant_id = assign.tenant_id
        AND model.code = assign.model_code
        AND model.entity_type_code = 'person_certificate'
  );

-- 业务范围只出现在施工和设计证上，不是每种资质都有，从型号上拿掉。
UPDATE dynamicbusiness.dynamic_model_field_assignment
SET deleted = true,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'uq_business_scope';

UPDATE dynamicbusiness.dynamic_field
SET deleted = true,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'uq_business_scope';

UPDATE dynamicbusiness.dynamic_operation
SET criteria = replace(criteria::text, '旧证到期日', '旧证的有效期结束')::jsonb,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND criteria::text LIKE '%旧证到期日%';

CREATE OR REPLACE FUNCTION dynamicbusiness.v477_certificate_fields(p jsonb, catalog text)
RETURNS jsonb
LANGUAGE plpgsql
AS $$
DECLARE
    kind text;
    item jsonb;
    key text;
    value jsonb;
    cleaned jsonb;
    code text;
    new_sort integer;
BEGIN
    IF p IS NULL THEN
        RETURN NULL;
    END IF;
    kind := jsonb_typeof(p);
    IF kind = 'array' THEN
        cleaned := '[]'::jsonb;
        FOR item IN SELECT element FROM jsonb_array_elements(p) AS element
        LOOP
            item := dynamicbusiness.v477_certificate_fields(item, catalog);
            IF item IS NULL THEN
                CONTINUE;
            END IF;
            cleaned := cleaned || jsonb_build_array(item);
        END LOOP;
        RETURN cleaned;
    END IF;
    IF kind = 'string' THEN
        IF p #>> '{}' = 'uq_business_scope' THEN
            RETURN NULL;
        END IF;
        RETURN p;
    END IF;
    IF kind <> 'object' THEN
        RETURN p;
    END IF;
    code := COALESCE(p ->> 'fieldCode', p ->> 'fieldKey', '');
    IF code = 'uq_business_scope' THEN
        RETURN NULL;
    END IF;
    cleaned := '{}'::jsonb;
    FOR key, value IN SELECT entry.key, entry.value FROM jsonb_each(p) AS entry
    LOOP
        IF key IN ('label', 'fieldName') AND code = 'certificate_valid_from' THEN
            cleaned := cleaned || jsonb_build_object(key, to_jsonb('有效期开始'::text));
        ELSIF key IN ('label', 'fieldName') AND code = 'certificate_valid_until' THEN
            cleaned := cleaned || jsonb_build_object(key, to_jsonb('有效期结束'::text));
        ELSIF key = 'description' AND code = 'certificate_valid_from' THEN
            cleaned := cleaned || jsonb_build_object(key, to_jsonb('有效期开始'::text));
        ELSIF key = 'description' AND code = 'certificate_valid_until' THEN
            cleaned := cleaned || jsonb_build_object(key, to_jsonb('有效期结束'::text));
        ELSE
            cleaned := cleaned || jsonb_build_object(key, dynamicbusiness.v477_certificate_fields(value, catalog));
        END IF;
    END LOOP;
    new_sort := NULL;
    IF catalog = 'unit_qualification' THEN
        new_sort := CASE code
            WHEN 'uq_grade_12' THEN 1
            WHEN 'uq_grade_petro' THEN 1
            WHEN 'uq_grade_design' THEN 1
            WHEN 'uq_grade_design_ab' THEN 1
            WHEN 'uq_grade_power' THEN 1
            WHEN 'uq_grade_cs' THEN 1
            WHEN 'uq_grade_secret' THEN 1
            WHEN 'contractor_unit_id' THEN 2
            WHEN 'certificate_no' THEN 3
            WHEN 'certificate_issuer' THEN 4
            WHEN 'certificate_issued_on' THEN 5
            WHEN 'certificate_valid_from' THEN 6
            WHEN 'certificate_valid_until' THEN 7
            WHEN 'uq_power_class' THEN 20
            WHEN 'uq_secret_business' THEN 20
            WHEN 'uq_license_scope' THEN 20
            WHEN 'certificate_attachment' THEN 90
            ELSE NULL
        END;
    ELSIF catalog = 'person_certificate' THEN
        new_sort := CASE code
            WHEN 'certificate_valid_from' THEN 16
            WHEN 'certificate_valid_until' THEN 17
            WHEN 'certificate_attachment' THEN 99
            ELSE NULL
        END;
    END IF;
    IF new_sort IS NOT NULL AND cleaned ? 'sortOrder' THEN
        cleaned := jsonb_set(cleaned, '{sortOrder}', to_jsonb(new_sort));
    END IF;
    RETURN cleaned;
END;
$$;

UPDATE dynamicbusiness.capability_component_projection
SET component_interface = dynamicbusiness.v477_certificate_fields(component_interface, entity_type_code),
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND (
      entity_type_code IN ('unit_qualification', 'person_certificate')
      OR component_interface::text LIKE '%uq_business_scope%'
      OR component_interface::text LIKE '%到期日%'
      OR component_interface::text LIKE '%有效期起%'
  );

UPDATE platformresource.pr_component_props AS props
SET props = dynamicbusiness.v477_certificate_fields(props.props::jsonb, '')::text,
    props_override = CASE
        WHEN props.props_override IS NULL OR btrim(props.props_override) = '' THEN props.props_override
        ELSE dynamicbusiness.v477_certificate_fields(props.props_override::jsonb, '')::text
    END,
    updater = 'V477',
    update_time = CURRENT_TIMESTAMP
WHERE props.deleted = false
  AND (
      props.props LIKE '%uq_business_scope%'
      OR props.props LIKE '%到期日%'
      OR props.props LIKE '%有效期起%'
      OR COALESCE(props.props_override, '') LIKE '%uq_business_scope%'
      OR COALESCE(props.props_override, '') LIKE '%到期日%'
      OR COALESCE(props.props_override, '') LIKE '%有效期起%'
  );

DROP FUNCTION dynamicbusiness.v477_certificate_fields(jsonb, text);
