-- 告警策略数据页按业务域「告警」列记录。
-- 停用型号「设备告警策略」上的旧记录仍划在这个域，点开就提示模型已删除。
-- 同名内容已经在「通用策略」上，但业务域是空的，这一页看不到。
-- 这里把正在用的记录划回告警，并停用旧记录。字段袋里还留着旧编码的，改成现在的字段编码。

CREATE OR REPLACE FUNCTION dynamicbusiness._v506_rename_json_key(obj jsonb, old_key text, new_key text)
RETURNS jsonb LANGUAGE plpgsql AS $$
BEGIN
  IF obj IS NULL OR old_key IS NULL OR new_key IS NULL OR old_key = new_key THEN RETURN obj; END IF;
  IF NOT (obj ? old_key) THEN RETURN obj; END IF;
  IF obj ? new_key THEN RETURN obj - old_key; END IF;
  RETURN (obj - old_key) || jsonb_build_object(new_key, obj -> old_key);
END; $$;

DO $$
DECLARE
  pair record;
BEGIN
  CREATE TEMP TABLE _v506_strategy_key (
    old_code text NOT NULL,
    new_code text NOT NULL
  ) ON COMMIT DROP;

  INSERT INTO _v506_strategy_key (old_code, new_code) VALUES
    ('F-1ef3213dac254a8baa4ddc16a6716811', 'strategy_conditions'),
    ('F-7e44a81b3d6a48deb01d6c6904ef0885', 'strategy_record_kind'),
    ('F-b63e189304ed4a99aa62b63a65add296', 'strategy_domain'),
    ('F-b81b72473dbc4437be3b05703f88cd13', 'strategy_action_mode'),
    ('F-5ffa44f60380442294040d659039c283', 'strategy_action_catalog'),
    ('F-9f3d97dac2014055ac75241a5d65d711', 'strategy_allowed_modes'),
    ('F-49fe507d57b045b488271b1657becb98', 'strategy_condition_catalog'),
    ('F-3b5489e0e83d48d6a4aa8208f9f42113', 'strategy_combine');

  FOR pair IN SELECT * FROM _v506_strategy_key LOOP
    UPDATE dynamicbusiness.ent_alarm_strategy_t123
    SET custom_fields = dynamicbusiness._v506_rename_json_key(custom_fields, pair.old_code, pair.new_code),
        updater = 'v506',
        update_time = CURRENT_TIMESTAMP
    WHERE deleted = false
      AND custom_fields ? pair.old_code;
  END LOOP;
END $$;

UPDATE dynamicbusiness.ent_alarm_strategy_t123 e
SET domain = 'alarm',
    updater = 'v506',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model m
WHERE e.model_id = m.id
  AND m.tenant_id = 123
  AND m.code = 'strategy_generic'
  AND m.deleted = false
  AND e.deleted = false
  AND (e.domain IS NULL OR btrim(e.domain) = '');

UPDATE dynamicbusiness.ent_alarm_strategy_t123 e
SET deleted = true,
    updater = 'v506',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model m
WHERE e.model_id = m.id
  AND m.tenant_id = 123
  AND m.name = '设备告警策略'
  AND m.deleted = true
  AND e.deleted = false
  AND e.status = 0;

UPDATE dynamicbusiness.dynamic_model_category_relation_t123 r
SET model_id = live.id,
    model_code = live.code,
    updater = 'v506',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model old_model,
     dynamicbusiness.dynamic_model live
WHERE r.model_id = old_model.id
  AND old_model.tenant_id = 123
  AND old_model.name = '设备告警策略'
  AND old_model.deleted = true
  AND live.tenant_id = 123
  AND live.code = 'strategy_generic'
  AND live.deleted = false
  AND r.deleted = false
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation_t123 own
    WHERE own.tenant_id = r.tenant_id
      AND own.category_id = r.category_id
      AND own.model_id = live.id
      AND own.deleted = false);

DROP FUNCTION dynamicbusiness._v506_rename_json_key(jsonb, text, text);
