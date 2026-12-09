package cn.cheers.x.emergency.command.service;

import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 一次应急动作的推送报文。
 *
 * 管什么：写成功之后，按这一次动作自己的那一行主题，给这一起事件组一条报文。主题是 emergency/{事件编号}/{动作}。
 * 不管什么：不写事件，不补主题行。这一次动作的主题行不在时，发送方不发。
 * 禁止：一次带上整棵步骤树或整段脉络。报文只放这一次动作。
 */
public final class EmergencyActionMessage {

    /** 事件主题这本目录。每一次动作各有一行，编码是 emergency_ 加上动作。 */
    public static final String TOPIC_CATALOG = "event_topic";

    /** 这一次动作在事件主题目录里的编码。动作对不上时返回空串。 */
    public static String topicCode(String action) {
        if (action == null || !action.matches("[A-Za-z0-9_-]+")) {
            return "";
        }
        return "emergency_" + action;
    }

    private static final Set<String> TIMELINE_KEYS = Set.of(
            "planId", "level", "nodeKey", "fromLevel", "toLevel", "description", "subject", "deadline",
            "source", "summary", "comment", "groupName", "role", "roster", "meetingNo",
            "issuer", "issuedAt", "transmitter", "transmittedAt", "orderContent",
            "receiveOrg", "receiveUnit", "receiver", "remark", "filler", "reviewer", "reviewedAt", "signature");

    private EmergencyActionMessage() {
    }

    /** 这一起事件、这一次动作的主题名。编号或动作空着时返回空串，调用方不发。 */
    public static String topic(long eventId, String action) {
        if (eventId <= 0 || action == null || !action.matches("[A-Za-z0-9_-]+")) {
            return "";
        }
        return "emergency/" + eventId + "/" + action;
    }

    /**
     * 组这一次的报文。事件读到的状态和等级放在顶上。步骤只带这一步。脉络只带这一条。
     * 告警只有这一次要加上或拿掉的那一条。
     */
    public static Map<String, Object> body(long eventId, String action, EntityRespDTO event, Map<String, Object> inputs) {
        Map<String, Object> safe = inputs == null ? Map.of() : inputs;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", String.valueOf(eventId));
        body.put("action", action);
        String facilityId = idText(value(event, "facility_id"));
        if (!facilityId.isEmpty()) {
            body.put("facilityId", facilityId);
        }
        String eventStatus = text(value(event, EmergencyCommandFields.EVENT_STATUS));
        if (!eventStatus.isEmpty()) {
            body.put("eventStatus", eventStatus);
        }
        String responseLevel = text(value(event, EmergencyCommandFields.RESPONSE_LEVEL));
        if (!responseLevel.isEmpty()) {
            body.put("responseLevel", responseLevel);
        }
        String level = text(safe.get("level"));
        if (!level.isEmpty()) {
            body.put("level", level);
        }
        String nodeKey = text(safe.get("nodeKey"));
        if (!nodeKey.isEmpty()) {
            body.put("nodeKey", nodeKey);
        }
        String runStatus = runStatus(action, safe);
        if (!runStatus.isEmpty()) {
            body.put("runStatus", runStatus);
        }
        if (EmergencyCommandFields.STEP_DONE.equals(runStatus)) {
            body.put("completedAt", now());
        } else if ("start_step".equals(action)) {
            body.put("startedAt", now());
        } else if ("set_step_status".equals(action) && EmergencyCommandFields.STEP_OPEN.equals(runStatus)) {
            body.put("completedAt", "");
        }
        body.put("timeline", timeline(action, safe, runStatus));
        Map<String, Object> alarm = alarm(action, safe, level, nodeKey);
        if (!alarm.isEmpty()) {
            body.put("alarm", alarm);
        }
        return body;
    }

    private static Map<String, Object> timeline(String action, Map<String, Object> inputs, String runStatus) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("recordId", UUID.randomUUID().toString());
        row.put("kind", kind(action));
        row.put("at", now());
        for (String key : TIMELINE_KEYS) {
            String value = text(inputs.get(key));
            if (!value.isEmpty()) {
                row.put(key, value);
            }
        }
        if ("from_alert".equals(action)) {
            row.put("source", "alert");
        } else if ("intake".equals(action) && !row.containsKey("source")) {
            row.put("source", "manual");
        }
        if ("set_flow_node".equals(action)) {
            String label = text(inputs.get("nodeLabel"));
            if (!label.isEmpty()) {
                row.put("description", label);
            }
        } else if ("stock_issue".equals(action)) {
            row.put("description", "已写出库单");
        } else if ("stock_confirm".equals(action)) {
            row.put("description", "已装车确认");
        } else if ("set_step_status".equals(action) && !runStatus.isEmpty()) {
            row.put("description", runStatus);
        }
        return row;
    }

    private static Map<String, Object> alarm(String action, Map<String, Object> inputs, String level, String nodeKey) {
        Map<String, Object> alarm = new LinkedHashMap<>();
        String stockText = text(inputs.get("alarmText"));
        if (!stockText.isEmpty()) {
            alarm.put("op", "upsert");
            alarm.put("kind", "notice");
            alarm.put("key", "stock:" + text(inputs.get("resourceId")));
            alarm.put("text", stockText);
            alarm.put("status", "告警");
            return alarm;
        }
        if (level.isEmpty() || nodeKey.isEmpty()) {
            return alarm;
        }
        String key = level + "|" + nodeKey;
        if ("arm_report_due".equals(action) || "mark_report_overdue".equals(action)) {
            alarm.put("op", "upsert");
            alarm.put("kind", "report");
            alarm.put("key", key);
            alarm.put("level", level);
            alarm.put("nodeKey", nodeKey);
            alarm.put("status", "mark_report_overdue".equals(action) ? "已超时" : "待上报");
            copy(alarm, inputs, "metricName", "anchor", "deadline");
            Object minutes = inputs.get("limitMinutes");
            if (minutes instanceof Number number && number.intValue() > 0) {
                alarm.put("limitMinutes", number.intValue());
            }
            if (text(alarm.get("metricName")).isEmpty()) {
                String subject = text(inputs.get("subject"));
                if (!subject.isEmpty()) {
                    alarm.put("metricName", subject);
                }
            }
            return alarm;
        }
        if ("mark_report_on_time".equals(action) || "submit_report".equals(action) || "complete_step".equals(action)
                || ("set_step_status".equals(action) && EmergencyCommandFields.STEP_DONE.equals(text(inputs.get("runStatus"))))) {
            alarm.put("op", "remove");
            alarm.put("kind", "report");
            alarm.put("key", key);
        }
        return alarm;
    }

    private static void copy(Map<String, Object> target, Map<String, Object> inputs, String... keys) {
        for (String key : keys) {
            String value = text(inputs.get(key));
            if (!value.isEmpty()) {
                target.put(key, value);
            }
        }
    }

    private static String runStatus(String action, Map<String, Object> inputs) {
        if ("start_step".equals(action)) {
            return EmergencyCommandFields.STEP_RUNNING;
        }
        if ("complete_step".equals(action)) {
            return EmergencyCommandFields.STEP_DONE;
        }
        if ("set_step_status".equals(action)) {
            return text(inputs.get("runStatus"));
        }
        return "";
    }

    private static String kind(String action) {
        return switch (action) {
            case "intake", "from_alert" -> "intake";
            case "start_response" -> "start_plan";
            case "change_level" -> "level_change";
            case "start_step" -> "step_started";
            case "complete_step" -> "step_completed";
            case "set_step_status" -> "step_status";
            case "assign_field_group" -> "field_group_assigned";
            case "set_flow_node" -> "flow_step";
            case "hold_emergency_meeting" -> "emergency_meeting";
            default -> action;
        };
    }

    private static Object value(EntityRespDTO event, String code) {
        if (event == null || code == null) {
            return null;
        }
        Object base = event.getBaseFields() == null ? null : event.getBaseFields().get(code);
        if (base != null && !text(base).isEmpty()) {
            return base;
        }
        return event.getCustomFields() == null ? null : event.getCustomFields().get(code);
    }

    private static String idText(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            return idText(map.get("id"));
        }
        return text(raw);
    }

    private static String text(Object raw) {
        if (raw == null) {
            return "";
        }
        String value = String.valueOf(raw).trim();
        return "null".equals(value) ? "" : value;
    }

    private static String now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
