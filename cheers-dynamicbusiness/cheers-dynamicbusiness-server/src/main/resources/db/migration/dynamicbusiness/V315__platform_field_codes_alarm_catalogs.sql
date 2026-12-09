-- V315：平台字段/型号全称式编码；告警补建退场前置数据
-- 依据：docs/治理机制/能力体系/术语对照与命名决议-平台字段编码与告警目录-20261127.md
-- 顺序：先给租户1补齐通用策略并转换旧设备告警策略，再统一改码，最后删旧型号。

CREATE OR REPLACE FUNCTION dynamicbusiness._v315_rename_json_key(obj jsonb, old_key text, new_key text)
RETURNS jsonb LANGUAGE plpgsql AS $$
BEGIN
  IF obj IS NULL OR old_key IS NULL OR new_key IS NULL OR old_key = new_key THEN RETURN obj; END IF;
  IF NOT (obj ? old_key) THEN RETURN obj; END IF;
  IF obj ? new_key THEN RETURN obj - old_key; END IF;
  RETURN (obj - old_key) || jsonb_build_object(new_key, obj -> old_key);
END; $$;

CREATE OR REPLACE FUNCTION dynamicbusiness._v315_rename_text(txt text, old_key text, new_key text)
RETURNS text LANGUAGE plpgsql AS $$
BEGIN
  IF txt IS NULL OR old_key IS NULL OR new_key IS NULL OR old_key = new_key THEN RETURN txt; END IF;
  RETURN replace(txt, old_key, new_key);
END; $$;

CREATE OR REPLACE FUNCTION dynamicbusiness._v315_scoped(condition text, model text)
RETURNS text LANGUAGE plpgsql AS $$
DECLARE parts text[];
BEGIN
  IF model IS NULL OR btrim(model) = '' OR condition LIKE '%:' || model || ':%' THEN
    RETURN condition;
  END IF;
  IF condition LIKE 'open:%' THEN
    RETURN 'open:' || model || ':' || substr(condition, 6);
  END IF;
  IF condition LIKE 'bit:%' THEN
    parts := string_to_array(condition, ':');
    IF array_length(parts, 1) = 3 THEN
      RETURN 'bit:' || model || ':' || parts[2] || ':' || parts[3];
    END IF;
  END IF;
  RETURN condition;
END; $$;


-- A. 租户1补齐通用策略型号与字段（以租户123为准，直接写全称式编码）
INSERT INTO dynamicbusiness.dynamic_field (
  code, name, type, unit, description, source, status, max_relations,
  index_strategy, options, provider_code, semantic_type,
  creator, create_time, updater, update_time, deleted, tenant_id, governance_status)
SELECT DISTINCT ON (mapped.code)
  mapped.code, src.name, src.type, src.unit, src.description, 'SYSTEM', src.status, src.max_relations,
  src.index_strategy, src.options, src.provider_code, src.semantic_type,
  'v315', CURRENT_TIMESTAMP, 'v315', CURRENT_TIMESTAMP, false, 1, src.governance_status
FROM dynamicbusiness.dynamic_field src
JOIN LATERAL (
  SELECT CASE src.name
    WHEN '记录种类' THEN 'strategy_record_kind'
    WHEN '策略条件' THEN 'strategy_conditions'
    WHEN '条件算法' THEN 'strategy_condition_match'
    WHEN '策略动作' THEN 'strategy_actions'
    WHEN '动作做法' THEN 'strategy_action_mode'
    WHEN '所属域' THEN 'strategy_domain'
    WHEN '条件目录' THEN 'strategy_condition_catalog'
    WHEN '动作目录' THEN 'strategy_action_catalog'
    WHEN '合并办法' THEN 'strategy_combine'
    WHEN '允许做法' THEN 'strategy_allowed_modes'
  END AS code
) mapped ON mapped.code IS NOT NULL
WHERE src.tenant_id = 123 AND src.deleted = false
  AND src.name IN ('记录种类','策略条件','条件算法','策略动作','动作做法','所属域','条件目录','动作目录','合并办法','允许做法')
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_field own
    WHERE own.tenant_id = 1 AND own.deleted = false AND own.code = mapped.code)
ORDER BY mapped.code, src.id;

INSERT INTO dynamicbusiness.dynamic_model (
  code, name, entity_type_code, description, status, sort,
  creator, create_time, updater, update_time, deleted, tenant_id, governance_status, domain)
SELECT 'strategy_generic', '通用策略', 'alarm_strategy', src.description, src.status, src.sort,
       'v315', CURRENT_TIMESTAMP, 'v315', CURRENT_TIMESTAMP, false, 1, src.governance_status, src.domain
FROM dynamicbusiness.dynamic_model src
WHERE src.tenant_id = 123 AND src.deleted = false AND src.name = '通用策略'
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model own
    WHERE own.tenant_id = 1 AND own.code = 'strategy_generic' AND own.deleted = false);

INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
  model_id, field_id, required, is_searchable, is_filterable, is_sortable, sort,
  creator, updater, deleted, tenant_id, model_code, field_code, collection_point,
  create_visible, edit_visible, detail_visible, field_source, default_value)
SELECT own_model.id, lib.id, src.required, src.is_searchable, src.is_filterable, src.is_sortable, src.sort,
       'v315', 'v315', false, 1, 'strategy_generic', lib.code, false,
       src.create_visible, src.edit_visible, src.detail_visible, 'SYSTEM', src.default_value
FROM dynamicbusiness.dynamic_model_field_assignment src
JOIN dynamicbusiness.dynamic_model src_model
  ON src_model.id = src.model_id AND src_model.tenant_id = 123 AND src_model.deleted = false AND src_model.name = '通用策略'
JOIN dynamicbusiness.dynamic_field src_field
  ON src_field.id = src.field_id AND src_field.tenant_id = 123 AND src_field.deleted = false
JOIN dynamicbusiness.dynamic_model own_model
  ON own_model.tenant_id = 1 AND own_model.code = 'strategy_generic' AND own_model.deleted = false
JOIN dynamicbusiness.dynamic_field lib
  ON lib.tenant_id = 1 AND lib.deleted = false
 AND lib.code = CASE src_field.name
    WHEN '记录种类' THEN 'strategy_record_kind'
    WHEN '策略条件' THEN 'strategy_conditions'
    WHEN '条件算法' THEN 'strategy_condition_match'
    WHEN '策略动作' THEN 'strategy_actions'
    WHEN '动作做法' THEN 'strategy_action_mode'
    WHEN '所属域' THEN 'strategy_domain'
    WHEN '条件目录' THEN 'strategy_condition_catalog'
    WHEN '动作目录' THEN 'strategy_action_catalog'
    WHEN '合并办法' THEN 'strategy_combine'
    WHEN '允许做法' THEN 'strategy_allowed_modes'
    ELSE src_field.code
  END
WHERE src.tenant_id = 123 AND src.deleted = false
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
    WHERE own.tenant_id = 1 AND own.model_id = own_model.id AND own.field_code = lib.code AND own.deleted = false);

-- 通用策略分类
INSERT INTO dynamicbusiness.dynamic_category (
  parent_id, name, code, category_type_code, level, sort, status, description,
  creator, updater, deleted, tenant_id, parent_code)
SELECT parent.id, '通用策略', 'strategy-generic', 'alarm_strategy', 1, 10, 1, '通用策略',
       'v315', 'v315', false, 1, parent.code
FROM dynamicbusiness.dynamic_category parent
WHERE parent.tenant_id = 1 AND parent.category_type_code = 'alarm_strategy'
  AND parent.parent_id IS NULL AND parent.deleted = false
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_category own
    WHERE own.tenant_id = 1 AND own.code = 'strategy-generic' AND own.deleted = false)
LIMIT 1;


-- B. 租户1：设备告警策略 → 通用策略；删除告警策略 cs-* 镜像
DO $$
DECLARE
  generic_model_id bigint;
  category_id bigint;
  models_code text;
  condition_code text;
  match_code text;
  execute_code text;
  rules_code text;
  src record;
  cond jsonb;
  model_item text;
  models jsonb;
  conditions jsonb;
  token text;
  item_code text;
  item_id bigint;
  selected jsonb;
  pub_code text;
  action_mode text;
  rule_ids jsonb;
  facility jsonb;
  next_id bigint;
BEGIN
  SELECT id INTO generic_model_id FROM dynamicbusiness.dynamic_model
  WHERE tenant_id = 1 AND code = 'strategy_generic' AND deleted = false;
  IF generic_model_id IS NULL THEN
    RAISE EXCEPTION 'v315: tenant 1 missing strategy_generic';
  END IF;
  SELECT id INTO category_id FROM dynamicbusiness.dynamic_category
  WHERE tenant_id = 1 AND code = 'strategy-generic' AND deleted = false;
  SELECT f.code INTO models_code FROM dynamicbusiness.dynamic_field f
  WHERE f.tenant_id = 1 AND f.deleted = false AND f.name = '适用型号' LIMIT 1;
  SELECT f.code INTO condition_code FROM dynamicbusiness.dynamic_field f
  WHERE f.tenant_id = 1 AND f.deleted = false AND f.name = '条件' LIMIT 1;
  SELECT f.code INTO match_code FROM dynamicbusiness.dynamic_field f
  WHERE f.tenant_id = 1 AND f.deleted = false AND f.name = '这些条件' LIMIT 1;
  SELECT f.code INTO execute_code FROM dynamicbusiness.dynamic_field f
  WHERE f.tenant_id = 1 AND f.deleted = false AND f.name = '成立之后' LIMIT 1;
  SELECT f.code INTO rules_code FROM dynamicbusiness.dynamic_field f
  WHERE f.tenant_id = 1 AND f.deleted = false AND f.name = '告警规则' LIMIT 1;

  -- domain row
  IF NOT EXISTS (SELECT 1 FROM dynamicbusiness.ent_alarm_strategy_t1 WHERE code = 'alarm' AND deleted = false) THEN
    INSERT INTO dynamicbusiness.ent_alarm_strategy_t1 (
      tenant_id, entity_type_code, model_id, domain, name, code, status, custom_fields,
      creator, create_time, updater, update_time, deleted, facility_id)
    VALUES (
      1, 'alarm_strategy', generic_model_id, 'alarm', '告警', 'alarm', 1,
      jsonb_build_object(
        'strategy_record_kind', 'DOMAIN',
        'strategy_condition_catalog', 'alarm_strategy',
        'strategy_action_catalog', 'alarm_rule',
        'strategy_combine', 'ALL',
        'strategy_allowed_modes', '不执行、执行'),
      'v315', CURRENT_TIMESTAMP, 'v315', CURRENT_TIMESTAMP, false, NULL);
  END IF;

  FOR src IN
    SELECT e.*
    FROM dynamicbusiness.ent_alarm_strategy_t1 e
    JOIN dynamicbusiness.dynamic_model m ON m.id = e.model_id AND m.deleted = false
    WHERE e.deleted = false AND e.status = 1 AND m.name = '设备告警策略'
  LOOP
    pub_code := 'pub-' || src.code;
    IF NOT EXISTS (SELECT 1 FROM dynamicbusiness.ent_alarm_strategy_t1 WHERE code = pub_code AND deleted = false) THEN
      models := COALESCE(src.custom_fields -> models_code, '[]'::jsonb);
      IF jsonb_typeof(models) = 'string' THEN
        models := jsonb_build_array(models #>> '{}');
      END IF;
      IF models = '[]'::jsonb OR models IS NULL THEN
        models := '[""]'::jsonb;
      END IF;
      conditions := COALESCE(src.custom_fields -> condition_code, '[]'::jsonb);
      IF jsonb_typeof(conditions) = 'string' THEN
        conditions := jsonb_build_array(conditions #>> '{}');
      END IF;
      selected := '[]'::jsonb;
      FOR cond IN SELECT * FROM jsonb_array_elements(conditions)
      LOOP
        FOR model_item IN SELECT COALESCE(NULLIF(value #>> '{}', 'ALL'), '') FROM jsonb_array_elements(models) AS value
        LOOP
          token := dynamicbusiness._v315_scoped(cond #>> '{}', model_item);
          item_code := 'cond-' || replace(token, ':', '-');
          SELECT id INTO item_id FROM dynamicbusiness.ent_alarm_strategy_t1 WHERE code = item_code AND deleted = false;
          IF item_id IS NULL THEN
            INSERT INTO dynamicbusiness.ent_alarm_strategy_t1 (
              tenant_id, entity_type_code, model_id, domain, name, code, status, custom_fields,
              creator, create_time, updater, update_time, deleted, facility_id)
            VALUES (
              1, 'alarm_strategy', generic_model_id, 'alarm', item_code, item_code, 1,
              jsonb_build_object(
                'strategy_record_kind', 'CONDITION',
                'strategy_domain', 'alarm',
                'strategy_conditions', token),
              'v315', CURRENT_TIMESTAMP, 'v315', CURRENT_TIMESTAMP, false, src.facility_id)
            RETURNING id INTO item_id;
          END IF;
          selected := selected || jsonb_build_array(item_id::text);
        END LOOP;
      END LOOP;

      IF COALESCE(src.custom_fields ->> execute_code, '') = 'RUN' THEN
        action_mode := '执行';
      ELSE
        action_mode := '不执行';
      END IF;

      rule_ids := '[]'::jsonb;
      IF rules_code IS NOT NULL AND src.custom_fields ? rules_code THEN
        IF jsonb_typeof(src.custom_fields -> rules_code) = 'array' THEN
          SELECT COALESCE(jsonb_agg(COALESCE(elem ->> 'id', elem #>> '{}')), '[]'::jsonb)
            INTO rule_ids
          FROM jsonb_array_elements(src.custom_fields -> rules_code) elem;
        END IF;
      END IF;

      INSERT INTO dynamicbusiness.ent_alarm_strategy_t1 (
        tenant_id, entity_type_code, model_id, domain, name, code, status, custom_fields,
        creator, create_time, updater, update_time, deleted, facility_id)
      VALUES (
        1, 'alarm_strategy', generic_model_id, 'alarm', src.name, pub_code, 1,
        jsonb_build_object(
          'strategy_record_kind', 'STRATEGY',
          'strategy_domain', 'alarm',
          'strategy_condition_match', COALESCE(src.custom_fields ->> match_code, 'ANY'),
          'strategy_action_mode', action_mode,
          'strategy_conditions', selected,
          'strategy_actions', rule_ids),
        'v315', CURRENT_TIMESTAMP, 'v315', CURRENT_TIMESTAMP, false, src.facility_id);
    END IF;

    UPDATE dynamicbusiness.ent_alarm_strategy_t1 SET status = 0, updater = 'v315', update_time = CURRENT_TIMESTAMP
    WHERE id = src.id;
  END LOOP;

  -- 删除告警策略镜像 cs-*
  DELETE FROM dynamicbusiness.ent_alarm_strategy_t1 e
  USING dynamicbusiness.dynamic_model m
  WHERE e.model_id = m.id AND m.name = '告警策略' AND e.code LIKE 'cs-%' AND e.deleted = false;
END $$;


-- C. 阈值告警拆到高限/低限/开关量（按填了哪些格）
UPDATE dynamicbusiness.ent_alarm_rule_t1 e
SET model_id = CASE
  WHEN COALESCE(e.custom_fields ->> hf.code, '') <> '' THEN hi.id
  WHEN COALESCE(e.custom_fields ->> lf.code, '') <> '' THEN lo.id
  WHEN COALESCE(e.custom_fields ->> cf.code, '') <> '' THEN sw.id
  ELSE e.model_id
END,
updater = 'v315', update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model m
JOIN dynamicbusiness.dynamic_model hi ON hi.tenant_id = 1 AND hi.name = '高限告警' AND hi.deleted = false
JOIN dynamicbusiness.dynamic_model lo ON lo.tenant_id = 1 AND lo.name = '低限告警' AND lo.deleted = false
JOIN dynamicbusiness.dynamic_model sw ON sw.tenant_id = 1 AND sw.name = '开关量告警' AND sw.deleted = false
LEFT JOIN LATERAL (SELECT code FROM dynamicbusiness.dynamic_field WHERE tenant_id = 1 AND deleted = false AND name = '高于' LIMIT 1) hf ON true
LEFT JOIN LATERAL (SELECT code FROM dynamicbusiness.dynamic_field WHERE tenant_id = 1 AND deleted = false AND name = '低于' LIMIT 1) lf ON true
LEFT JOIN LATERAL (SELECT code FROM dynamicbusiness.dynamic_field WHERE tenant_id = 1 AND deleted = false AND name = '比较值' LIMIT 1) cf ON true
WHERE e.model_id = m.id AND m.tenant_id = 1 AND m.name = '阈值告警' AND e.deleted = false;

UPDATE dynamicbusiness.ent_alarm_rule_t123 e
SET model_id = CASE
  WHEN COALESCE(e.custom_fields ->> hf.code, '') <> '' THEN hi.id
  WHEN COALESCE(e.custom_fields ->> lf.code, '') <> '' THEN lo.id
  WHEN COALESCE(e.custom_fields ->> cf.code, '') <> '' THEN sw.id
  ELSE e.model_id
END,
updater = 'v315', update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model m
JOIN dynamicbusiness.dynamic_model hi ON hi.tenant_id = 123 AND hi.name = '高限告警' AND hi.deleted = false
JOIN dynamicbusiness.dynamic_model lo ON lo.tenant_id = 123 AND lo.name = '低限告警' AND lo.deleted = false
JOIN dynamicbusiness.dynamic_model sw ON sw.tenant_id = 123 AND sw.name = '开关量告警' AND sw.deleted = false
LEFT JOIN LATERAL (SELECT code FROM dynamicbusiness.dynamic_field WHERE tenant_id = 123 AND deleted = false AND name = '低于' LIMIT 1) lf ON true
LEFT JOIN LATERAL (SELECT code FROM dynamicbusiness.dynamic_field WHERE tenant_id = 123 AND deleted = false AND name = '高于' LIMIT 1) hf ON true
LEFT JOIN LATERAL (SELECT code FROM dynamicbusiness.dynamic_field WHERE tenant_id = 123 AND deleted = false AND name = '比较值' LIMIT 1) cf ON true
WHERE e.model_id = m.id AND m.tenant_id = 123 AND m.name = '阈值告警' AND e.deleted = false;

CREATE TEMP TABLE _v315_field_map (tenant_id bigint, old_code text, new_code text, field_name text) ON COMMIT DROP;
CREATE TEMP TABLE _v315_model_map (tenant_id bigint, old_code text, new_code text, model_name text) ON COMMIT DROP;
INSERT INTO _v315_field_map (tenant_id, old_code, new_code, field_name) VALUES
(123, 'F-decd69b367944759b2723dffeaa72850', 'alarm_rule_low_recover', $$低于恢复$$),
(1, 'F-e2da7b2991d748c79a0180527eb7ab39', 'alarm_rule_device_model', $$型号$$),
(1, 'F-2152f8f34dd54798b344b6db2187f4df', 'alarm_rule_pattern_text', $$模式$$),
(123, 'F-06da614bf118464c8d1922ce91cce18d', 'strategy_condition_match', $$条件算法$$),
(123, 'F-471fe2c2cedc4181987e6fcdb5afc47c', 'linkage_mode', $$联动方式$$),
(123, 'F-2d1cbdec985343abaefbd1a6bbecd630', 'strategy_actions', $$策略动作$$),
(1, 'F-ba30eff29dc44aecbefa3bd73ad1468f', 'alarm_rule_time_window', $$时间窗$$),
(123, 'F-393a05185f6b4617a7edacaa30379a24', 'alarm_response_time', $$允许响应时间$$),
(123, 'F-74e55e4a72ff464088759b84593e95f3', 'work_order_plan_end', $$计划结束$$),
(123, 'F-52a7a4b98e914e76ad44308a4cdf6dec', 'alarm_rule_low_limit', $$低于$$),
(123, 'FLD-ALM-003', 'alarm_type', $$告警类型$$),
(1, 'F-26f1d3f90be042f68d5808dd3722b89e', 'alarm_rule_low_limit', $$低于$$),
(1, 'F-98b790b9236845a4ae9294e76b84eb75', 'work_order_assignee', $$执行人$$),
(123, 'F-4caa3bbacc99442b9cefdc192af6a362', 'linkage_trigger_mode', $$触发方式$$),
(1, 'F-1e512830a557451cbab3d1c6f72c2380', 'alarm_rule_high_recover', $$高于恢复$$),
(123, 'F-52da82e319184f80b6cb40d030d5c017', 'linkage_event_topics', $$联动事件$$),
(1, 'FLD-ALM-003', 'alarm_type', $$告警类型$$),
(1, 'F-8fabce0dfb2d449694d4f11920758537', 'alarm_linkage_note', $$联动$$),
(1, 'F-21632da6634545b6b9dcb420f55854f4', 'work_order_plan_start', $$计划开始$$),
(123, 'F-55ee83e5da144730bb88be64e3e0705c', 'alarm_rule_pattern_text', $$模式$$),
(1, 'F-d1f68560fb4d4704a7dd5439f1282a06', 'work_order_equipment', $$设备$$),
(123, 'F-5ffa44f60380442294040d659039c283', 'strategy_action_catalog', $$动作目录$$),
(1, 'F-f56445f73fbf4c4aa47254f7c54f8ef2', 'alarm_shelved_until', $$搁置到$$),
(125, 'F-5a415b6a488e4611b6270c258634f01a', 'alarm_location', $$告警位置$$),
(123, 'F-6fb90a47274748a3b708ad32a7dc4ce0', 'linkage_execution', $$执行方式$$),
(125, 'F-fc48518df33248019760c25715db8b72', 'alarm_level', $$告警级别$$),
(1, 'F-f9d22832fd5c4dacbbd76b6161e27155', 'linkage_match_target', $$配对填到$$),
(1, 'F-9d3df844928d4c44bfec831a1e32dcb0', 'work_order_cause', $$原因$$),
(123, 'F-17a6a76eca6c4cb6b0f7f0b4f6285e35', 'work_order_fault_phenomenon', $$故障现象$$),
(123, 'FLD-ALM-002', 'alarm_level', $$告警级别$$),
(1, 'F-b2475c32df0243a19a5826a80e9a83df', 'alarm_handling_trace', $$处理脉络$$),
(123, 'F-9109adfb19074ae88d0c221765080b6a', 'alarm_rule_high_recover', $$高于恢复$$),
(123, 'F-7e44a81b3d6a48deb01d6c6904ef0885', 'strategy_record_kind', $$记录种类$$),
(123, 'F-b18fc54d36cd4e1baa0a8e6bfd2ef282', 'alarm_consequence', $$后果$$),
(1, 'F-731170cd0cb54c78a961e06a2b8cd49c', 'alarm_trigger_value', $$触发值$$),
(1, 'F-536fc0e7ddef4d848deae19df60aae78', 'linkage_trigger_mode', $$触发方式$$),
(125, 'F-a698e49863f84df89271b73f790af191', 'alarm_trigger_value', $$触发值$$),
(123, 'F-f0e7d73506d74e4bbd1228beab506932', 'work_order_spare_parts', $$备件$$),
(123, 'F-eee1459150174864bb4bdc213e32a54a', 'alarm_rule_rate_limit', $$变化率限值$$),
(123, 'F-7dce1ffaf2b3479aa1976f625e4cd451', 'alarm_rule_high_limit', $$高于$$),
(123, 'FLD-ALM-005', 'alarm_content', $$告警内容$$),
(1, 'F-400b9294618c497a8d10f8bd6a34345b', 'alarm_rule_low_recover', $$低于恢复$$),
(1, 'F-009abe402ebc4877b3ce4b50d7fa079e', 'alarm_rule_compare_value', $$比较值$$),
(1, 'F-08bfa490a40347a3b7ad45ec1ca616bd', 'alarm_cause', $$原因$$),
(123, 'F-9d3df844928d4c44bfec831a1e32dcb0', 'work_order_cause', $$原因$$),
(1, 'F-74e55e4a72ff464088759b84593e95f3', 'work_order_plan_end', $$计划结束$$),
(123, 'F-607feecb66014aeb8c397a2eea5f0726', 'alarm_rule_point_code', $$点位编号$$),
(1, 'F-9c3730c9b2fe4af8aa9547d8f0d59d97', 'alarm_rule_point_code', $$点位编号$$),
(123, 'F-401943c536fd4efc81ef4d3803059819', 'alarm_rule_time_window', $$时间窗$$),
(123, 'F-943f0454d6e844d898cd10769b677728', 'work_order_team', $$班组$$),
(1, 'F-5967e5ecc1fd45a38287df4bf1dc30ad', 'work_order_remedy', $$措施$$),
(1, 'F-3e317f98b4634931913a414f1e9cfad3', 'linkage_event_topics', $$联动事件$$),
(1, 'FLD-ALM-002', 'alarm_level', $$告警级别$$),
(1, 'FLD-ALM-005', 'alarm_content', $$告警内容$$),
(123, 'F-ea4401b519284219bfd3131f8f2a41eb', 'work_order_handle_time', $$处理时刻$$),
(1, 'F-c417b06b0a2143c4bee0abeb84494f59', 'alarm_rule_compare_op', $$比较方式$$),
(123, 'F-76bedb6664ae4bd79c9030b7998f51ef', 'alarm_point', $$告警点位$$),
(1, 'F-0e2f905cc8c14269b39987af8cb6aec1', 'alarm_consequence', $$后果$$),
(123, 'F-eab3948990634cea86b887e0585e19a4', 'alarm_review_status', $$复核状态$$),
(1, 'F-17a6a76eca6c4cb6b0f7f0b4f6285e35', 'work_order_fault_phenomenon', $$故障现象$$),
(1, 'F-8fc43c2efd40458183c5f4171d98f7e8', 'alarm_review_status', $$复核状态$$),
(123, 'F-cee97990fca94209843b87ca2b3022e5', 'alarm_shelved_until', $$搁置到$$),
(123, 'F-8b628f56951f46e58ec78a0470ec22bf', 'work_order_labor_hours', $$工时$$),
(123, 'F-d1f68560fb4d4704a7dd5439f1282a06', 'work_order_equipment', $$设备$$),
(1, 'F-9f81ad6c87554a7b9f5501606ccb9843', 'linkage_action', $$执行动作$$),
(123, 'F-3034a5b607f64c989be49fc11375c171', 'work_order_status', $$工单状态$$),
(123, 'F-168c5cd4638e4da5b97ed76727cc63f0', 'alarm_linkage_note', $$联动$$),
(1, 'F-095195cbeec7457d8dbd6098e74f9a02', 'linkage_execution', $$执行方式$$),
(1, 'F-8b628f56951f46e58ec78a0470ec22bf', 'work_order_labor_hours', $$工时$$),
(123, 'F-f7dfc6858cd6442197c93b22c08ec345', 'alarm_rule_device_model', $$型号$$),
(123, 'F-37e536267f4c44e38d515b54b56ab971', 'alarm_trigger_value', $$触发值$$),
(123, 'F-1ef3213dac254a8baa4ddc16a6716811', 'strategy_conditions', $$策略条件$$),
(123, 'FLD-ALM-004', 'alarm_time', $$告警时间$$),
(1, 'F-fa1dabf80982452486c1b508c4fa619e', 'linkage_source', $$联动来源$$),
(123, 'F-5af2392021e74edab4cf0f66753cdebb', 'alarm_location', $$告警位置$$),
(123, 'F-5eb074d7eaa44d4f873c53ed8ccfc3eb', 'alarm_rule_compare_op', $$比较方式$$),
(1, 'F-943f0454d6e844d898cd10769b677728', 'work_order_team', $$班组$$),
(125, 'F-416a5295113447e38304cf3ffd8552e2', 'alarm_threshold', $$告警阈值$$),
(123, 'F-145b7fcffd144b8f9097238a0c84f3c1', 'alarm_rule_compare_value', $$比较值$$),
(123, 'F-1561ba7639244b4b80bd89b39153aeb8', 'linkage_match_key', $$配对依据$$),
(123, 'F-b63e189304ed4a99aa62b63a65add296', 'strategy_domain', $$所属域$$),
(123, 'F-59784b7cbf854b509a8624165a7f0cee', 'linkage_action', $$执行动作$$),
(1, 'F-3034a5b607f64c989be49fc11375c171', 'work_order_status', $$工单状态$$),
(1, 'F-489d1bdcccb2443ba05fbb14cdcc751d', 'alarm_location', $$告警位置$$),
(1, 'F-92d46e69ec504dc3b46c690959642fa6', 'alarm_rule_children', $$子规则$$),
(123, 'F-98b790b9236845a4ae9294e76b84eb75', 'work_order_assignee', $$执行人$$),
(123, 'F-f1c520f1adfa4afd9f828d6eaa454aef', 'alarm_cause', $$原因$$),
(123, 'F-5967e5ecc1fd45a38287df4bf1dc30ad', 'work_order_remedy', $$措施$$),
(123, 'F-f28221a960e44a05a02454b1b11563c1', 'linkage_source', $$联动来源$$),
(1, 'F-951db3e2044842c28c2c0a96a76baaba', 'linkage_match_key', $$配对依据$$),
(1, 'F-d9cca797a3154a6a86cf88aebacf6a78', 'work_order_content', $$工作内容$$),
(123, 'F-72b0cd40af40447c8414e41fac8ff60e', 'work_order_repair_request', $$报修$$),
(123, 'F-0a7c20b65036496c8df8e2da5349ca0b', 'alarm_handling_trace', $$处理脉络$$),
(1, 'F-f0e7d73506d74e4bbd1228beab506932', 'work_order_spare_parts', $$备件$$),
(123, 'F-9f3d97dac2014055ac75241a5d65d711', 'strategy_allowed_modes', $$允许做法$$),
(1, 'F-6ab7b01899354ff4a06b39b9e39f842c', 'alarm_device', $$告警设备$$),
(123, 'F-4cb2279bab914e2db10e8278e771a2c0', 'work_order_actual_finish', $$实际完工$$),
(123, 'F-21632da6634545b6b9dcb420f55854f4', 'work_order_plan_start', $$计划开始$$),
(123, 'FLD-ALM-006', 'alarm_handling_status', $$告警状态$$),
(1, 'F-72b0cd40af40447c8414e41fac8ff60e', 'work_order_repair_request', $$报修$$),
(123, 'F-e1537e723fe74fb3a3b10fb780a96009', 'work_order_actual_start', $$实际开工$$),
(1, 'FLD-ALM-006', 'alarm_handling_status', $$告警状态$$),
(1, 'F-02b298f69e4a4bd29ef40c8c69eb0184', 'alarm_rule_logic', $$逻辑$$),
(123, 'F-f4763bfee18f40d5b54b6d52d0c3df66', 'alarm_rule_logic', $$逻辑$$),
(123, 'F-49fe507d57b045b488271b1657becb98', 'strategy_condition_catalog', $$条件目录$$),
(1, 'F-ab8046d1cf684e2092c9ec69aae5631f', 'alarm_threshold', $$告警阈值$$),
(125, 'F-f9c0df2aa7494d97ab8c3e8f88760e59', 'alarm_content', $$告警内容$$),
(123, 'F-37f174489ecb4aa0802440b90bdefc2a', 'alarm_rule_children', $$子规则$$),
(1, 'F-8bc358ba7e6a4d25bb40eec445eba431', 'alarm_response_time', $$允许响应时间$$),
(123, 'F-a5bf04585ade4e9fa1ebd10021c86ed9', 'alarm_threshold', $$告警阈值$$),
(1, 'F-e1537e723fe74fb3a3b10fb780a96009', 'work_order_actual_start', $$实际开工$$),
(123, 'F-d9cca797a3154a6a86cf88aebacf6a78', 'work_order_content', $$工作内容$$),
(125, 'F-a1d19dbfccbd48d59619f400e321865f', 'alarm_point', $$告警点位$$),
(1, 'F-e5e764d6d3a643b2a1795a0f09c197fd', 'alarm_rule_high_limit', $$高于$$),
(125, 'F-5076c819d088428cab795fc89331e662', 'alarm_device', $$告警设备$$),
(1, 'F-4cb2279bab914e2db10e8278e771a2c0', 'work_order_actual_finish', $$实际完工$$),
(1, 'F-cc44897a2fb94447bbb139f24cc4a4c6', 'linkage_mode', $$联动方式$$),
(125, 'F-f67441c0cc724e21a77484a0cc25c482', 'alarm_handling_status', $$处理状态$$),
(1, 'F-025413c25eab46ddb01c51e1fce924ba', 'alarm_rule_rate_limit', $$变化率限值$$),
(123, 'F-88253b49dad345858054f28c4948edd3', 'alarm_device', $$告警设备$$),
(1, 'F-daaef832ab79497abf15a3eb0bea15aa', 'alarm_point', $$告警点位$$),
(123, 'F-6406a223a83747e5bae60dfdc5d4565e', 'linkage_match_target', $$配对填到$$),
(1, 'F-ea4401b519284219bfd3131f8f2a41eb', 'work_order_handle_time', $$处理时刻$$),
(123, 'F-3b5489e0e83d48d6a4aa8208f9f42113', 'strategy_combine', $$合并办法$$),
(123, 'F-b81b72473dbc4437be3b05703f88cd13', 'strategy_action_mode', $$动作做法$$);
INSERT INTO _v315_model_map (tenant_id, old_code, new_code, model_name) VALUES
(1, 'MODEL-d5c7199c227c48d08ed0afe446af5a6c', 'alarm_record', $$告警记录$$),
(123, 'MODEL-d1366d7d7ddd4ef0ba2c4cfaf5d7e702', 'alarm_record', $$告警记录$$),
(1, 'MODEL-ef8631a39d224f309447a0e962f64077', 'alarm_rule_rate', $$变化率告警$$),
(1, 'MODEL-8e3c9ca208a14df29f6ef6c01953dc02', 'alarm_rule_pattern', $$异常模式告警$$),
(1, 'MODEL-d220e8101cd14b77997c8139801d949e', 'alarm_rule_combined', $$组合条件告警$$),
(123, 'MODEL-3aa5ebad6b60449eb520328d7c7a3219', 'alarm_rule_rate', $$变化率告警$$),
(123, 'MODEL-02a2cad610f1495185ad3c67edd563d3', 'alarm_rule_pattern', $$异常模式告警$$),
(1, 'MODEL-b6e8e62c3ac347ef96a48979cb9126f8', 'work_order_upkeep', $$保养$$),
(123, 'MODEL-9804b9b55fea4f16a49f7b655a33abe5', 'alarm_rule_combined', $$组合条件告警$$),
(1, 'MODEL-fcd40e72220f4301b2c3d0f677c7c1fd', 'work_order_repair', $$维修$$),
(1, 'MODEL-260339455ef64125bce4ff3ef256ea3e', 'work_order_patrol', $$巡检$$),
(123, 'MODEL-fcd40e72220f4301b2c3d0f677c7c1fd', 'work_order_repair', $$维修$$),
(123, 'MODEL-260339455ef64125bce4ff3ef256ea3e', 'work_order_patrol', $$巡检$$),
(123, 'MODEL-b6e8e62c3ac347ef96a48979cb9126f8', 'work_order_upkeep', $$保养$$),
(123, 'MODEL-5d385baec2a5439a81dcda43bb61d013', 'linkage_alarm_rule', $$告警联动$$),
(125, 'MODEL-d4d338a3d54940a7bbbd8716652d422b', 'alarm_record', $$告警记录$$),
(123, 'MODEL-4cd16228e0a14d8fab405708f90009a5', 'strategy_generic', $$通用策略$$),
(1, 'MODEL-ee6507c184844c248e89d9679345fdd7', 'alarm_rule_high', $$高限告警$$),
(1, 'MODEL-767f844a594f46d5984ef646da2a9344', 'alarm_rule_low', $$低限告警$$),
(1, 'MODEL-21ef09403f5346859d43143a0efb0505', 'alarm_rule_switch', $$开关量告警$$),
(123, 'MODEL-a02d90be175d4ffaa7ddb1b1c988e251', 'alarm_rule_high', $$高限告警$$),
(123, 'MODEL-aa5356d3d1904e92a8f440d3d3088505', 'alarm_rule_low', $$低限告警$$),
(123, 'MODEL-3ef324ff7e91451a99a540d73d07c8d1', 'alarm_rule_switch', $$开关量告警$$);

-- D. 字段改码
UPDATE dynamicbusiness.dynamic_model_field_assignment a
SET field_code = m.new_code, field_id = f_new.id
FROM _v315_field_map m
JOIN dynamicbusiness.dynamic_field f_new
  ON f_new.tenant_id = m.tenant_id AND f_new.code = m.new_code AND f_new.deleted = false
WHERE a.tenant_id = m.tenant_id AND a.field_code = m.old_code AND a.deleted = false
  AND m.old_code <> m.new_code
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment x
    WHERE x.tenant_id = a.tenant_id AND x.model_id = a.model_id AND x.field_code = m.new_code AND x.deleted = false);

UPDATE dynamicbusiness.dynamic_entity_type_base_field b
SET field_code = m.new_code, library_field_id = f_new.id
FROM _v315_field_map m
JOIN dynamicbusiness.dynamic_field f_new
  ON f_new.tenant_id = m.tenant_id AND f_new.code = m.new_code AND f_new.deleted = false
WHERE b.tenant_id = m.tenant_id AND b.field_code = m.old_code AND b.deleted = false
  AND m.old_code <> m.new_code
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field x
    WHERE x.tenant_id = b.tenant_id AND x.entity_type_code = b.entity_type_code
      AND x.field_code = m.new_code AND x.deleted = false);

UPDATE dynamicbusiness.dynamic_field f
SET deleted = true, updater = 'v315', update_time = CURRENT_TIMESTAMP
FROM _v315_field_map m
WHERE f.tenant_id = m.tenant_id AND f.code = m.old_code AND f.deleted = false
  AND m.old_code <> m.new_code
  AND EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_field n
    WHERE n.tenant_id = m.tenant_id AND n.code = m.new_code AND n.deleted = false);

UPDATE dynamicbusiness.dynamic_field f
SET code = m.new_code, source = 'SYSTEM', updater = 'v315', update_time = CURRENT_TIMESTAMP
FROM _v315_field_map m
WHERE f.tenant_id = m.tenant_id AND f.code = m.old_code AND f.deleted = false
  AND m.old_code <> m.new_code
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_field n
    WHERE n.tenant_id = m.tenant_id AND n.code = m.new_code AND n.deleted = false);

UPDATE dynamicbusiness.dynamic_model_field_assignment a
SET field_code = m.new_code
FROM _v315_field_map m
WHERE a.tenant_id = m.tenant_id AND a.field_code = m.old_code AND a.deleted = false AND m.old_code <> m.new_code;

UPDATE dynamicbusiness.dynamic_entity_type_base_field b
SET field_code = m.new_code
FROM _v315_field_map m
WHERE b.tenant_id = m.tenant_id AND b.field_code = m.old_code AND b.deleted = false AND m.old_code <> m.new_code;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_alarm_t1') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_alarm_t1 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 1 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_alarm_t123') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_alarm_t123 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 123 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_alarm_t125') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_alarm_t125 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 125 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_alarm_rule_t1') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_alarm_rule_t1 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 1 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_alarm_rule_t123') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_alarm_rule_t123 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 123 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_alarm_strategy_t1') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_alarm_strategy_t1 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 1 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_alarm_strategy_t123') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_alarm_strategy_t123 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 123 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_linkage_t1') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_linkage_t1 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 1 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_linkage_t123') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_linkage_t123 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 123 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_work_order_t1') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_work_order_t1 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 1 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


DO $$ BEGIN
  IF to_regclass('dynamicbusiness.ent_work_order_t123') IS NULL THEN RETURN; END IF;
  UPDATE dynamicbusiness.ent_work_order_t123 e
  SET custom_fields = dynamicbusiness._v315_rename_json_key(e.custom_fields, m.old_code, m.new_code)
  FROM _v315_field_map m
  WHERE m.tenant_id = 123 AND e.custom_fields ? m.old_code AND m.old_code <> m.new_code;
END $$;


UPDATE dynamicbusiness.model_crud_form_definition d
SET crud_form_fields = dynamicbusiness._v315_rename_text(d.crud_form_fields::text, m.old_code, m.new_code)::jsonb
FROM _v315_field_map m
WHERE d.tenant_id = m.tenant_id AND d.crud_form_fields::text LIKE '%' || m.old_code || '%' AND m.old_code <> m.new_code;

UPDATE dynamicbusiness.capability_component_projection p
SET component_interface = dynamicbusiness._v315_rename_text(p.component_interface::text, m.old_code, m.new_code)::jsonb
FROM _v315_field_map m
WHERE p.tenant_id = m.tenant_id AND p.component_interface::text LIKE '%' || m.old_code || '%' AND m.old_code <> m.new_code;

-- E. 型号改码
UPDATE dynamicbusiness.dynamic_model m
SET code = map.new_code, updater = 'v315', update_time = CURRENT_TIMESTAMP
FROM _v315_model_map map
WHERE m.tenant_id = map.tenant_id AND m.code = map.old_code AND m.deleted = false
  AND map.old_code <> map.new_code
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model x
    WHERE x.tenant_id = map.tenant_id AND x.code = map.new_code AND x.deleted = false);

UPDATE dynamicbusiness.dynamic_model_field_assignment a
SET model_code = map.new_code
FROM _v315_model_map map
WHERE a.tenant_id = map.tenant_id AND a.model_code = map.old_code AND a.deleted = false AND map.old_code <> map.new_code;

UPDATE dynamicbusiness.dynamic_model_category_relation r
SET model_code = map.new_code
FROM _v315_model_map map
WHERE r.tenant_id = map.tenant_id AND r.model_code = map.old_code AND r.deleted = false AND map.old_code <> map.new_code;

UPDATE dynamicbusiness.dynamic_field
SET source = 'SYSTEM', updater = 'v315', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND (
  code LIKE 'alarm_%' OR code LIKE 'strategy_%' OR code LIKE 'linkage_%' OR code LIKE 'work_order_%'
);

-- 告警规则「型号」改为选择型号
UPDATE dynamicbusiness.dynamic_field
SET type = 'MODEL_SELECT',
    options = '{"targetEntityTypeCode":"equipment"}',
    updater = 'v315', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND code = 'alarm_rule_device_model';

-- F. 废弃旧策略/行为/阈值型号
UPDATE dynamicbusiness.dynamic_model
SET status = 0, deleted = true, updater = 'v315', update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code IN ('alarm_strategy','alarm_rule')
  AND name IN ('告警策略','设备告警策略','运行状态','按设计抑制','阈值告警');

-- 联动型号名统一
UPDATE dynamicbusiness.dynamic_model
SET name = '告警联动', code = 'linkage_alarm_rule', updater = 'v315', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND entity_type_code = 'linkage' AND name IN ('告警联动','联动规则')
  AND code <> 'linkage_alarm_rule'
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model x
    WHERE x.tenant_id = dynamic_model.tenant_id AND x.code = 'linkage_alarm_rule' AND x.deleted = false);

DROP FUNCTION IF EXISTS dynamicbusiness._v315_rename_json_key(jsonb, text, text);
DROP FUNCTION IF EXISTS dynamicbusiness._v315_rename_text(text, text, text);
DROP FUNCTION IF EXISTS dynamicbusiness._v315_scoped(text, text);
