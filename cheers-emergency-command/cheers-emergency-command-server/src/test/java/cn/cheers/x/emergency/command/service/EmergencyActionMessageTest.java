package cn.cheers.x.emergency.command.service;

import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmergencyActionMessageTest {

    @Test
    void topicUsesTheSelectedEventAndThisAction() {
        assertEquals("emergency_complete_step", EmergencyActionMessage.topicCode("complete_step"));
        assertEquals("emergency/16/complete_step", EmergencyActionMessage.topic(16, "complete_step"));
        assertEquals("", EmergencyActionMessage.topic(0, "complete_step"));
        assertEquals("", EmergencyActionMessage.topic(16, "complete/step"));
    }

    @Test
    void oneStepDoesNotCarryTheTree() {
        EntityRespDTO event = new EntityRespDTO();
        event.setBaseFields(Map.of("facility_id", 44, "event_status", "后期处置", "response_level", "II"));
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("level", "aftermath");
        inputs.put("nodeKey", "a-2");
        Map<String, Object> body = EmergencyActionMessage.body(16, "complete_step", event, inputs);
        assertEquals("16", body.get("eventId"));
        assertEquals("44", body.get("facilityId"));
        assertEquals("aftermath", body.get("level"));
        assertEquals("a-2", body.get("nodeKey"));
        assertEquals("已完成", body.get("runStatus"));
        assertFalse(body.containsKey("levels"));
        assertFalse(body.containsKey("timeline") && String.valueOf(body.get("timeline")).contains("stepTree"));
        @SuppressWarnings("unchecked")
        Map<String, Object> timeline = (Map<String, Object>) body.get("timeline");
        assertEquals("step_completed", timeline.get("kind"));
        @SuppressWarnings("unchecked")
        Map<String, Object> alarm = (Map<String, Object>) body.get("alarm");
        assertEquals("remove", alarm.get("op"));
        assertEquals("aftermath|a-2", alarm.get("key"));
    }

    @Test
    void reportDueUpsertsOneAlarm() {
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("level", "II");
        inputs.put("nodeKey", "ii-1");
        inputs.put("metricName", "电话报告");
        inputs.put("limitMinutes", 15);
        inputs.put("anchor", "intake");
        inputs.put("deadline", "2026-10-15T07:00:00");
        Map<String, Object> body = EmergencyActionMessage.body(16, "arm_report_due", null, inputs);
        @SuppressWarnings("unchecked")
        Map<String, Object> alarm = (Map<String, Object>) body.get("alarm");
        assertEquals("upsert", alarm.get("op"));
        assertEquals("report", alarm.get("kind"));
        assertEquals("电话报告", alarm.get("metricName"));
        assertEquals(15, alarm.get("limitMinutes"));
        assertTrue(body.containsKey("timeline"));
    }
}
