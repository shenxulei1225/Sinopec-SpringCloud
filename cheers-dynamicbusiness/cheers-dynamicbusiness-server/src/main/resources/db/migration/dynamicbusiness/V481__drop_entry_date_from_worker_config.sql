-- 进场日期不是资质证书的字段。外部施工人员也不再把这一栏当作自己的字段。
-- 管什么：从人员字段、型号分配和页面配置里拿掉进场日期。资质证书这页的栏名改为资质证书。
-- 不管什么：不改证书型号。不删人员表上已经有的日期列。
-- 禁止：打开配置时再把进场日期加回列候选。

UPDATE dynamicbusiness.dynamic_model_field_assignment
SET deleted = true,
    updater = 'V481',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'entry_date';

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET deleted = true,
    updater = 'V481',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'entry_date';

UPDATE dynamicbusiness.dynamic_field
SET deleted = true,
    updater = 'V481',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'entry_date'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_entity_type_base_field AS base
      WHERE base.deleted = false
        AND base.field_code = dynamic_field.code
        AND base.tenant_id = dynamic_field.tenant_id
  );

UPDATE dynamicbusiness.dm_data_tab_layout
SET column_meta = jsonb_set(column_meta, '{label}', '"资质证书"'::jsonb, false),
    updater = 'V481',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'person_certificate'
  AND column_meta->>'label' = '人员资质';

UPDATE platformresource.pr_component_props
SET name = replace(name, '人员资质', '资质证书'),
    updater = 'V481',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND name LIKE '%人员资质%';

CREATE OR REPLACE FUNCTION dynamicbusiness.v481_strip_entry_date(p jsonb)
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
            IF jsonb_typeof(item) = 'string' AND item #>> '{}' = 'entry_date' THEN
                CONTINUE;
            END IF;
            IF jsonb_typeof(item) = 'object'
               AND (item ->> 'fieldCode' = 'entry_date' OR item ->> 'fieldKey' = 'entry_date') THEN
                CONTINUE;
            END IF;
            cleaned := cleaned || jsonb_build_array(dynamicbusiness.v481_strip_entry_date(item));
        END LOOP;
        RETURN cleaned;
    END IF;
    IF kind = 'object' THEN
        cleaned := '{}'::jsonb;
        FOR key, value IN SELECT entry.key, entry.value FROM jsonb_each(p) AS entry
        LOOP
            cleaned := cleaned || jsonb_build_object(key, dynamicbusiness.v481_strip_entry_date(value));
        END LOOP;
        RETURN cleaned;
    END IF;
    RETURN p;
END;
$$;

UPDATE dynamicbusiness.capability_component_projection
SET component_interface = dynamicbusiness.v481_strip_entry_date(component_interface),
    updater = 'V481',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND component_interface::text LIKE '%entry_date%';

UPDATE platformresource.pr_component_props AS props
SET props = dynamicbusiness.v481_strip_entry_date(props.props::jsonb)::text,
    props_override = CASE
        WHEN props.props_override IS NULL OR btrim(props.props_override) = '' THEN props.props_override
        ELSE dynamicbusiness.v481_strip_entry_date(props.props_override::jsonb)::text
    END,
    updater = 'V481',
    update_time = CURRENT_TIMESTAMP
WHERE props.deleted = false
  AND (
      props.props LIKE '%entry_date%'
      OR COALESCE(props.props_override, '') LIKE '%entry_date%'
  );

DROP FUNCTION dynamicbusiness.v481_strip_entry_date(jsonb);
