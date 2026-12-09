-- 应急动作挂到事件主题下的「应急指挥」。
-- 目录按分类列主题。没有分类关系时，这一行不出现在树上。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_category (
    parent_id, name, code, category_type_code, level, sort, status, creator, tenant_id)
SELECT root.id, '应急指挥', 'event-topic-emergency', 'event_topic', 2, 20, 1, 'V435', root.tenant_id
FROM dynamic_category root
WHERE root.deleted = false
  AND root.category_type_code = 'event_topic'
  AND root.code = 'event_topic_root'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_category own
      WHERE own.deleted = false
        AND own.tenant_id = root.tenant_id
        AND own.code = 'event-topic-emergency');

UPDATE dynamic_category cat
SET tree_path = '/' || cat.parent_id || '/' || cat.id || '/',
    level = 2
WHERE cat.deleted = false
  AND cat.code = 'event-topic-emergency'
  AND cat.parent_id IS NOT NULL
  AND (cat.tree_path IS NULL OR cat.tree_path = '');

INSERT INTO dynamic_model_category_relation_t1 (
    model_id, category_id, entity_type_code, sort, creator, tenant_id, model_code, category_code)
SELECT 2584, cat.id, 'event_topic', 0, 'V435', cat.tenant_id,
       'MODEL-e5048a363fc54f668ada92067fae5cc0', cat.code
FROM dynamic_category cat
WHERE cat.deleted = false AND cat.tenant_id = 1 AND cat.code = 'event-topic-emergency'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_category_relation_t1 own
      WHERE own.deleted = false AND own.tenant_id = 1
        AND own.category_id = cat.id AND own.model_id = 2584);

INSERT INTO dynamic_entity_category_relation_t1 (
    entity_id, category_id, entity_type_code, sort, creator, tenant_id)
SELECT topic.id, cat.id, 'event_topic', 0, 'V435', 1
FROM ent_push_topic_t1 topic
JOIN dynamic_category cat
  ON cat.deleted = false AND cat.tenant_id = 1 AND cat.code = 'event-topic-emergency'
WHERE topic.deleted = false AND topic.code = 'emergency_event_action'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_category_relation_t1 own
      WHERE own.deleted = false AND own.tenant_id = 1
        AND own.entity_type_code = 'event_topic'
        AND own.entity_id = topic.id AND own.category_id = cat.id);

INSERT INTO dynamic_model_category_relation_t123 (
    model_id, category_id, entity_type_code, sort, creator, tenant_id, model_code, category_code)
SELECT 2591, cat.id, 'event_topic', 0, 'V435', cat.tenant_id,
       'MODEL-ef1e5ecc77d442478028188b2a1655ba', cat.code
FROM dynamic_category cat
WHERE cat.deleted = false AND cat.tenant_id = 123 AND cat.code = 'event-topic-emergency'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_category_relation_t123 own
      WHERE own.deleted = false AND own.tenant_id = 123
        AND own.category_id = cat.id AND own.model_id = 2591);

INSERT INTO dynamic_entity_category_relation_t123 (
    entity_id, category_id, entity_type_code, sort, creator, tenant_id)
SELECT topic.id, cat.id, 'event_topic', 0, 'V435', 123
FROM ent_event_topic_t123 topic
JOIN dynamic_category cat
  ON cat.deleted = false AND cat.tenant_id = 123 AND cat.code = 'event-topic-emergency'
WHERE topic.deleted = false AND topic.code = 'emergency_event_action'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_category_relation_t123 own
      WHERE own.deleted = false AND own.tenant_id = 123
        AND own.entity_type_code = 'event_topic'
        AND own.entity_id = topic.id AND own.category_id = cat.id);

INSERT INTO dynamic_model_category_relation_t125 (
    model_id, category_id, entity_type_code, sort, creator, tenant_id, model_code, category_code)
SELECT 2589, cat.id, 'event_topic', 0, 'V435', cat.tenant_id,
       'MODEL-21de7200bc764433b570a150d1b1b905', cat.code
FROM dynamic_category cat
WHERE cat.deleted = false AND cat.tenant_id = 125 AND cat.code = 'event-topic-emergency'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_category_relation_t125 own
      WHERE own.deleted = false AND own.tenant_id = 125
        AND own.category_id = cat.id AND own.model_id = 2589);

INSERT INTO dynamic_entity_category_relation_t125 (
    entity_id, category_id, entity_type_code, sort, creator, tenant_id)
SELECT topic.id, cat.id, 'event_topic', 0, 'V435', 125
FROM ent_event_topic_t125 topic
JOIN dynamic_category cat
  ON cat.deleted = false AND cat.tenant_id = 125 AND cat.code = 'event-topic-emergency'
WHERE topic.deleted = false AND topic.code = 'emergency_event_action'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_category_relation_t125 own
      WHERE own.deleted = false AND own.tenant_id = 125
        AND own.entity_type_code = 'event_topic'
        AND own.entity_id = topic.id AND own.category_id = cat.id);
