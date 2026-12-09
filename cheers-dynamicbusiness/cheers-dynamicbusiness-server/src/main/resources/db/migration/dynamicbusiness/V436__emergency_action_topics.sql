-- 每一次要推送的应急动作各有一行事件主题，都挂在「应急指挥」分类下。
-- 原来那一行总的「应急动作」不再留在目录里。
SET search_path TO dynamicbusiness;

CREATE TEMP TABLE emergency_push_topic (
    sort_no integer,
    action text,
    topic_name text
);

INSERT INTO emergency_push_topic (sort_no, action, topic_name) VALUES
    (1, 'intake', '人工接报'),
    (2, 'from_alert', '告警转入'),
    (3, 'assess_accept', '研判成立'),
    (4, 'assess_reject', '研判不成立'),
    (5, 'enter_warning', '进入预警'),
    (6, 'start_response', '启动响应'),
    (7, 'change_level', '改变级别'),
    (8, 'resume_response', '回到响应'),
    (9, 'enter_aftermath', '进入后期处置'),
    (10, 'close_case', '结案'),
    (11, 'start_step', '开始步骤'),
    (12, 'complete_step', '完成步骤'),
    (13, 'set_step_status', '改选步骤状态'),
    (14, 'submit_report', '上报信息'),
    (15, 'arm_report_due', '记下上报截止'),
    (16, 'mark_report_on_time', '记下按时上报'),
    (17, 'mark_report_overdue', '记下上报超时'),
    (18, 'form_command_group', '成立应急指挥小组'),
    (19, 'assign_command_seat', '确定指挥组人员'),
    (20, 'assign_field_group', '指派现场工作组'),
    (21, 'hold_emergency_meeting', '召开应急会议'),
    (22, 'issue_response_order', '发出指令单'),
    (23, 'set_flow_node', '记下流程位置'),
    (24, 'stock_issue', '调拨资源'),
    (25, 'stock_confirm', '装车确认');

UPDATE ent_push_topic_t1
SET deleted = true, updater = 'V436', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND code = 'emergency_event_action';

UPDATE ent_event_topic_t123
SET deleted = true, updater = 'V436', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND code = 'emergency_event_action';

UPDATE ent_event_topic_t125
SET deleted = true, updater = 'V436', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND code = 'emergency_event_action';

UPDATE dynamic_entity_category_relation_t1 rel
SET deleted = true, updater = 'V436', update_time = CURRENT_TIMESTAMP
FROM ent_push_topic_t1 topic
WHERE rel.deleted = false
  AND rel.entity_type_code = 'event_topic'
  AND rel.entity_id = topic.id
  AND topic.code = 'emergency_event_action';

UPDATE dynamic_entity_category_relation_t123 rel
SET deleted = true, updater = 'V436', update_time = CURRENT_TIMESTAMP
FROM ent_event_topic_t123 topic
WHERE rel.deleted = false
  AND rel.entity_type_code = 'event_topic'
  AND rel.entity_id = topic.id
  AND topic.code = 'emergency_event_action';

UPDATE dynamic_entity_category_relation_t125 rel
SET deleted = true, updater = 'V436', update_time = CURRENT_TIMESTAMP
FROM ent_event_topic_t125 topic
WHERE rel.deleted = false
  AND rel.entity_type_code = 'event_topic'
  AND rel.entity_id = topic.id
  AND topic.code = 'emergency_event_action';

INSERT INTO ent_push_topic_t1 (
    tenant_id, entity_type_code, model_id, name, code, sort, status, deleted, creator,
    f_b2803c19be774051b1af38d9e13a760a)
SELECT 1, 'event_topic', 2584, topic.topic_name, 'emergency_' || topic.action, topic.sort_no, 1, false, 'V436',
       'emergency/{eventId}/' || topic.action
FROM emergency_push_topic topic
WHERE NOT EXISTS (
    SELECT 1 FROM ent_push_topic_t1 existing
    WHERE existing.deleted = false AND existing.code = 'emergency_' || topic.action);

INSERT INTO ent_event_topic_t123 (
    tenant_id, entity_type_code, model_id, name, code, sort, status, deleted, creator,
    f_696d23e0541845208db3b3524d219a61)
SELECT 123, 'event_topic', 2591, topic.topic_name, 'emergency_' || topic.action, topic.sort_no, 1, false, 'V436',
       'emergency/{eventId}/' || topic.action
FROM emergency_push_topic topic
WHERE NOT EXISTS (
    SELECT 1 FROM ent_event_topic_t123 existing
    WHERE existing.deleted = false AND existing.code = 'emergency_' || topic.action);

INSERT INTO ent_event_topic_t125 (
    tenant_id, entity_type_code, model_id, name, code, sort, status, deleted, creator,
    f_f8d7a3e62e3b4356bfad0f39c027f5a7)
SELECT 125, 'event_topic', 2589, topic.topic_name, 'emergency_' || topic.action, topic.sort_no, 1, false, 'V436',
       'emergency/{eventId}/' || topic.action
FROM emergency_push_topic topic
WHERE NOT EXISTS (
    SELECT 1 FROM ent_event_topic_t125 existing
    WHERE existing.deleted = false AND existing.code = 'emergency_' || topic.action);

INSERT INTO dynamic_entity_category_relation_t1 (
    entity_id, category_id, entity_type_code, sort, creator, tenant_id)
SELECT topic.id, cat.id, 'event_topic', topic.sort, 'V436', 1
FROM ent_push_topic_t1 topic
JOIN dynamic_category cat
  ON cat.deleted = false AND cat.tenant_id = 1 AND cat.code = 'event-topic-emergency'
WHERE topic.deleted = false AND topic.code LIKE 'emergency_%' AND topic.code <> 'emergency_event_action'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_category_relation_t1 own
      WHERE own.deleted = false AND own.tenant_id = 1
        AND own.entity_type_code = 'event_topic'
        AND own.entity_id = topic.id AND own.category_id = cat.id);

INSERT INTO dynamic_entity_category_relation_t123 (
    entity_id, category_id, entity_type_code, sort, creator, tenant_id)
SELECT topic.id, cat.id, 'event_topic', topic.sort, 'V436', 123
FROM ent_event_topic_t123 topic
JOIN dynamic_category cat
  ON cat.deleted = false AND cat.tenant_id = 123 AND cat.code = 'event-topic-emergency'
WHERE topic.deleted = false AND topic.code LIKE 'emergency_%' AND topic.code <> 'emergency_event_action'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_category_relation_t123 own
      WHERE own.deleted = false AND own.tenant_id = 123
        AND own.entity_type_code = 'event_topic'
        AND own.entity_id = topic.id AND own.category_id = cat.id);

INSERT INTO dynamic_entity_category_relation_t125 (
    entity_id, category_id, entity_type_code, sort, creator, tenant_id)
SELECT topic.id, cat.id, 'event_topic', topic.sort, 'V436', 125
FROM ent_event_topic_t125 topic
JOIN dynamic_category cat
  ON cat.deleted = false AND cat.tenant_id = 125 AND cat.code = 'event-topic-emergency'
WHERE topic.deleted = false AND topic.code LIKE 'emergency_%' AND topic.code <> 'emergency_event_action'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_category_relation_t125 own
      WHERE own.deleted = false AND own.tenant_id = 125
        AND own.entity_type_code = 'event_topic'
        AND own.entity_id = topic.id AND own.category_id = cat.id);
