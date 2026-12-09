-- 外部施工人员不记出生日期和籍贯。
-- 人员资质改称资质证书。这本目录列表上的名称列改称证书名称。
-- 管什么：去掉这两个字段，改目录名、菜单名、人身上那一栏的名称，以及证书目录的名称列叫法。
-- 不管什么：不改所属单位怎么选。不删已经加在人员表上的列。人员列表的名称列仍叫名称。
-- 禁止：打开页面时再把这两个字段加回去。

UPDATE dynamicbusiness.dynamic_model_field_assignment
SET deleted = true,
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code IN ('birth_date', 'native_place');

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET deleted = true,
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'external_worker'
  AND field_code IN ('birth_date', 'native_place');

UPDATE dynamicbusiness.dynamic_field
SET deleted = true,
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code IN ('birth_date', 'native_place')
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_entity_type_base_field base
      WHERE base.deleted = false
        AND base.field_code = dynamic_field.code
        AND base.tenant_id = dynamic_field.tenant_id
  );

UPDATE dynamicbusiness.dynamic_field
SET name = '资质证书',
    description = '这个人的资质证书',
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'held_person_certificates';

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET field_name = '资质证书',
    description = '这个人的资质证书',
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'held_person_certificates';

UPDATE dynamicbusiness.dynamic_entity_type
SET name = '资质证书',
    physical_column_mapping = COALESCE(physical_column_mapping, '{}'::jsonb)
        || '{"fieldLabels":{"name":"证书名称"}}'::jsonb,
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'person_certificate';

UPDATE dynamicbusiness.tenant_portal_menu
SET title = '资质证书',
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND page_code = 'work-person-certificate';

CREATE OR REPLACE FUNCTION dynamicbusiness.v476_strip_census(p jsonb)
RETURNS jsonb
LANGUAGE plpgsql
AS $$
DECLARE
    kind text;
    item jsonb;
    key text;
    value jsonb;
    cleaned jsonb;
BEGIN
    IF p IS NULL THEN
        RETURN NULL;
    END IF;
    kind := jsonb_typeof(p);
    IF kind = 'array' THEN
        cleaned := '[]'::jsonb;
        FOR item IN SELECT element FROM jsonb_array_elements(p) AS element
        LOOP
            IF jsonb_typeof(item) = 'string'
               AND item #>> '{}' IN ('birth_date', 'native_place') THEN
                CONTINUE;
            END IF;
            IF jsonb_typeof(item) = 'object'
               AND (
                   item ->> 'fieldCode' IN ('birth_date', 'native_place')
                   OR item ->> 'fieldKey' IN ('birth_date', 'native_place')
               ) THEN
                CONTINUE;
            END IF;
            cleaned := cleaned || jsonb_build_array(dynamicbusiness.v476_strip_census(item));
        END LOOP;
        RETURN cleaned;
    END IF;
    IF kind = 'object' THEN
        cleaned := '{}'::jsonb;
        FOR key, value IN SELECT entry.key, entry.value FROM jsonb_each(p) AS entry
        LOOP
            cleaned := cleaned || jsonb_build_object(key, dynamicbusiness.v476_strip_census(value));
        END LOOP;
        RETURN cleaned;
    END IF;
    RETURN p;
END;
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v476_relabel_certificate_name(p jsonb)
RETURNS jsonb
LANGUAGE plpgsql
AS $$
DECLARE
    kind text;
    item jsonb;
    key text;
    value jsonb;
    cleaned jsonb;
BEGIN
    IF p IS NULL THEN
        RETURN NULL;
    END IF;
    kind := jsonb_typeof(p);
    IF kind = 'array' THEN
        cleaned := '[]'::jsonb;
        FOR item IN SELECT element FROM jsonb_array_elements(p) AS element
        LOOP
            cleaned := cleaned || jsonb_build_array(dynamicbusiness.v476_relabel_certificate_name(item));
        END LOOP;
        RETURN cleaned;
    END IF;
    IF kind = 'object' THEN
        cleaned := '{}'::jsonb;
        FOR key, value IN SELECT entry.key, entry.value FROM jsonb_each(p) AS entry
        LOOP
            IF key = 'label'
               AND (p ->> 'fieldKey' = 'name' OR p ->> 'fieldCode' = 'name')
               AND p ->> 'label' IN ('名称', 'name') THEN
                cleaned := cleaned || jsonb_build_object(key, to_jsonb('证书名称'::text));
            ELSE
                cleaned := cleaned || jsonb_build_object(key, dynamicbusiness.v476_relabel_certificate_name(value));
            END IF;
        END LOOP;
        RETURN cleaned;
    END IF;
    RETURN p;
END;
$$;

UPDATE dynamicbusiness.capability_component_projection
SET component_interface = dynamicbusiness.v476_strip_census(component_interface),
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND component_interface::text LIKE '%birth_date%'
   OR (deleted = false AND component_interface::text LIKE '%native_place%');

UPDATE dynamicbusiness.capability_component_projection
SET component_interface = dynamicbusiness.v476_relabel_certificate_name(component_interface),
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'person_certificate';

UPDATE platformresource.pr_component_props AS props
SET props = dynamicbusiness.v476_strip_census(props.props::jsonb)::text,
    props_override = CASE
        WHEN props.props_override IS NULL OR btrim(props.props_override) = '' THEN props.props_override
        ELSE dynamicbusiness.v476_strip_census(props.props_override::jsonb)::text
    END,
    updater = 'V476',
    update_time = CURRENT_TIMESTAMP
WHERE props.deleted = false
  AND (
      props.props LIKE '%birth_date%'
      OR props.props LIKE '%native_place%'
      OR COALESCE(props.props_override, '') LIKE '%birth_date%'
      OR COALESCE(props.props_override, '') LIKE '%native_place%'
  );

DROP FUNCTION dynamicbusiness.v476_strip_census(jsonb);
DROP FUNCTION dynamicbusiness.v476_relabel_certificate_name(jsonb);
