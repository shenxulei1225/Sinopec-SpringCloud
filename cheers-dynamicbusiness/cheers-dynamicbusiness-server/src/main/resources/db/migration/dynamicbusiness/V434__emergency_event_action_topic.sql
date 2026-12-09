-- 应急动作主题。一条名字规则，事件编号在中间，动作在最后一段。
-- 页面订 emergency/{选中的事件}/# 。集团订 emergency/# 。
-- 已有这条编码时不另插一行。
SET search_path TO dynamicbusiness;

INSERT INTO ent_push_topic_t1 (
    tenant_id, entity_type_code, model_id, name, code, status, deleted, creator,
    f_b2803c19be774051b1af38d9e13a760a)
SELECT tenant_id, 'event_topic', model_id, '应急动作', 'emergency_event_action', 1, false, 'V434',
       'emergency/{eventId}/{action}'
FROM ent_push_topic_t1
WHERE code = 'inspection_execution_step' AND deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM ent_push_topic_t1 existing
      WHERE existing.code = 'emergency_event_action' AND existing.deleted = false)
LIMIT 1;

INSERT INTO ent_event_topic_t123 (
    tenant_id, entity_type_code, model_id, name, code, status, deleted, creator,
    f_696d23e0541845208db3b3524d219a61)
SELECT tenant_id, 'event_topic', model_id, '应急动作', 'emergency_event_action', 1, false, 'V434',
       'emergency/{eventId}/{action}'
FROM ent_event_topic_t123
WHERE code = 'inspection_execution_step' AND deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM ent_event_topic_t123 existing
      WHERE existing.code = 'emergency_event_action' AND existing.deleted = false)
LIMIT 1;

INSERT INTO ent_event_topic_t125 (
    tenant_id, entity_type_code, model_id, name, code, status, deleted, creator,
    f_f8d7a3e62e3b4356bfad0f39c027f5a7)
SELECT tenant_id, 'event_topic', model_id, '应急动作', 'emergency_event_action', 1, false, 'V434',
       'emergency/{eventId}/{action}'
FROM ent_event_topic_t125
WHERE code = 'inspection_execution_step' AND deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM ent_event_topic_t125 existing
      WHERE existing.code = 'emergency_event_action' AND existing.deleted = false)
LIMIT 1;
