-- 申请账号已经不用。上一轮只关掉了新建、修改、详情上的显示。
-- 字段还在，配置页读的能力投影里也还在，所以页签里仍能看到。
-- 管什么：删掉这个字段，并从已生成的能力投影里拿掉。
-- 不管什么：不改配置页代码。不删单位表上已经加过的列。
-- 禁止：打开配置时再补这个字段。

UPDATE dynamicbusiness.dynamic_model_field_assignment
SET deleted = true,
    updater = 'V475',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'apply_user_id';

UPDATE dynamicbusiness.dynamic_entity_type_base_field
SET deleted = true,
    updater = 'V475',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND field_code = 'apply_user_id';

UPDATE dynamicbusiness.dynamic_field
SET deleted = true,
    updater = 'V475',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code = 'apply_user_id';

CREATE OR REPLACE FUNCTION dynamicbusiness.v475_strip_apply_user(p jsonb)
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
            IF jsonb_typeof(item) = 'string' AND item #>> '{}' = 'apply_user_id' THEN
                CONTINUE;
            END IF;
            IF jsonb_typeof(item) = 'object'
               AND (
                   item ->> 'fieldCode' = 'apply_user_id'
                   OR item ->> 'fieldKey' = 'apply_user_id'
                   OR item ->> 'code' = 'apply_user_id'
               ) THEN
                CONTINUE;
            END IF;
            cleaned := cleaned || jsonb_build_array(dynamicbusiness.v475_strip_apply_user(item));
        END LOOP;
        RETURN cleaned;
    END IF;
    IF kind = 'object' THEN
        cleaned := '{}'::jsonb;
        FOR key, value IN SELECT entry.key, entry.value FROM jsonb_each(p) AS entry
        LOOP
            cleaned := cleaned || jsonb_build_object(key, dynamicbusiness.v475_strip_apply_user(value));
        END LOOP;
        RETURN cleaned;
    END IF;
    RETURN p;
END;
$$;

UPDATE dynamicbusiness.capability_component_projection
SET component_interface = dynamicbusiness.v475_strip_apply_user(component_interface),
    updater = 'V475',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND component_interface::text LIKE '%apply_user_id%';

DROP FUNCTION dynamicbusiness.v475_strip_apply_user(jsonb);
