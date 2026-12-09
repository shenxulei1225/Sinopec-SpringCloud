package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmergencyReportClockTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 29, 12, 0, 0);

    @Test
    void levelThreeAndAbove_phoneAndWritten_startFromIntake() {
        JSONObject flow = flow("达到Ⅲ级及以上时，15分钟内向集团公司应急值班室电话报告，1小时内书面报告。");
        List<EmergencyReportClock.Limit> limits = EmergencyReportClock.limits(
                null, null, null, flow, "I", false);
        assertEquals(List.of(15L, 60L), limits.stream().map(EmergencyReportClock.Limit::minutes).toList());
        assertEquals(EmergencyReportClock.FROM_INTAKE, limits.get(0).from());

        JSONArray timeline = new JSONArray();
        timeline.add(row("intake", null, "2026-11-29T11:50:00", null));
        List<EmergencyReportClock.Write> writes = EmergencyReportClock.decide(limits, timeline, NOW);
        assertEquals(2, writes.size());
        assertEquals(EmergencyReportClock.OP_ARM, writes.get(0).operation());
        assertEquals(15L, writes.get(0).limitMinutes());
        assertEquals(EmergencyReportClock.FROM_INTAKE, writes.get(0).anchor());
        assertTrue(writes.get(0).subject().contains("12:05"));
        assertEquals(EmergencyReportClock.OP_ARM, writes.get(1).operation());
        assertTrue(writes.get(1).subject().contains("12:50"));
    }

    @Test
    void levelFour_doesNotUseTheFifteenMinuteRule() {
        JSONObject flow = flow("达到Ⅲ级及以上时，15分钟内向集团公司应急值班室电话报告，1小时内书面报告。");
        assertTrue(EmergencyReportClock.limits(null, null, null, flow, "IV", false).isEmpty());
    }

    @Test
    void noReportSentence_writesNothing() {
        JSONObject flow = flow("检查24小时应急通讯、抢修物资和撤离路线。");
        assertTrue(EmergencyReportClock.limits(null, null, null, flow, "I", false).isEmpty());
    }

    @Test
    void missingIntake_doesNotInventDeadline() {
        JSONObject flow = flow("达到Ⅲ级及以上时，15分钟内电话报告。");
        List<EmergencyReportClock.Limit> limits = EmergencyReportClock.limits(
                null, null, null, flow, "II", false);
        assertTrue(EmergencyReportClock.decide(limits, new JSONArray(), NOW).isEmpty());
    }

    @Test
    void followUpStartsFromFirstReport_andIsNotRepeated() {
        JSONObject flow = flow("初报后3小时内续报，每日6:00、16:00更新。");
        List<EmergencyReportClock.Limit> limits = EmergencyReportClock.limits(
                null, null, null, flow, "III", false);
        assertEquals(1, limits.size());
        assertEquals(180L, limits.get(0).minutes());
        JSONArray timeline = new JSONArray();
        timeline.add(row("submit_report", "III", "2026-11-29T10:00:00", "form-1"));
        List<EmergencyReportClock.Write> first = EmergencyReportClock.decide(limits, timeline, NOW);
        assertEquals(EmergencyReportClock.OP_ARM, first.get(0).operation());
        timeline.add(row("report_due", "III", "2026-11-29T10:00:00", first.get(0).nodeKey()));
        timeline.getJSONObject(1).put("deadline", first.get(0).deadline());
        timeline.add(row("submit_report", "III", "2026-11-29T12:00:00", first.get(0).nodeKey()));
        List<EmergencyReportClock.Write> second = EmergencyReportClock.decide(limits, timeline, NOW);
        assertEquals(EmergencyReportClock.OP_ON_TIME, second.get(0).operation());
        timeline.add(row("report_on_time", "III", "2026-11-29T12:00:01", first.get(0).nodeKey()));
        assertTrue(EmergencyReportClock.decide(limits, timeline, NOW.plusHours(2)).isEmpty());
    }

    @Test
    void overdueAlarmLeavesTheListAfterTheReport() {
        JSONArray timeline = new JSONArray();
        timeline.add(due("II", "ii-6#15", "intake"));
        timeline.add(row("report_overdue", "II", "2026-11-29T11:00:00", "ii-6#15"));
        timeline.add(due("II", "ii-7#60", "intake"));
        timeline.add(row("report_overdue", "II", "2026-11-29T11:00:00", "ii-7#60"));
        assertEquals(2, EmergencyReportClock.alarms(timeline, NOW).size());
        timeline.add(row("submit_report", "II", "2026-11-29T12:10:00", "ii-6"));
        List<EmergencyReportClock.Alarm> left = EmergencyReportClock.alarms(timeline, NOW);
        assertEquals(1, left.size());
        assertEquals("ii-7#60", left.get(0).nodeKey());
    }

    @Test
    void reportFlow_levelFourKeepsTheUnitClock_andSkipsTheGroupClock() {
        String raw = """
                {"nodes":[
                  {"id":"unit","label":"所属单位应急领导小组","contactId":null},
                  {"id":"duty","label":"公司应急值班室","contactId":93}
                ],"edges":[{"id":"unit-duty","source":"unit","target":"duty","side":"down","label":"5分钟","reports":[
                  {"id":"phone","kind":"initial","whenLevel":"","limit":{"type":"minutes","minutes":5,"from":"intake"}},
                  {"id":"group","kind":"initial","whenLevel":"III+","limit":{"type":"minutes","minutes":10,"from":"intake"}}
                ]}]}
                """;
        assertTrue(InformationReportFlow.configured(raw));
        JSONArray timeline = new JSONArray();
        timeline.add(row("intake", null, "2026-11-29T11:50:00", null));
        List<EmergencyReportClock.Limit> levelFour = InformationReportFlow.limits(raw, "IV", NOW, timeline);
        assertEquals(List.of(5L), levelFour.stream().map(EmergencyReportClock.Limit::minutes).toList());
        List<EmergencyReportClock.Limit> levelOne = InformationReportFlow.limits(raw, "I", NOW, timeline);
        assertEquals(List.of(5L, 10L), levelOne.stream().map(EmergencyReportClock.Limit::minutes).toList());
        List<EmergencyReportClock.Write> writes = EmergencyReportClock.decide(levelFour, timeline, NOW);
        assertEquals(EmergencyReportClock.OP_ARM, writes.get(0).operation());
        assertTrue(writes.get(0).subject().contains("11:55"));
    }

    @Test
    void reportFlow_dailyClockArmsTheNextTime_withoutAnIntake() {
        String raw = """
                {"nodes":[
                  {"id":"unit","label":"所属单位应急领导小组","contactId":null},
                  {"id":"duty","label":"公司应急值班室","contactId":93}
                ],"edges":[{"id":"unit-duty","source":"unit","target":"duty","side":"down","label":"续报","reports":[
                  {"id":"follow-daily","kind":"followup","whenLevel":"","limit":{"type":"daily","times":["06:00","16:00"]}}
                ]}]}
                """;
        List<EmergencyReportClock.Limit> limits = InformationReportFlow.limits(raw, "IV", NOW, new JSONArray());
        assertEquals(1, limits.size());
        assertEquals(EmergencyReportClock.FROM_DAILY, limits.get(0).from());
        assertTrue(limits.get(0).nodeKey().contains("2026-11-29T16-00"));
        List<EmergencyReportClock.Write> writes = EmergencyReportClock.decide(limits, new JSONArray(), NOW);
        assertEquals(EmergencyReportClock.OP_ARM, writes.get(0).operation());
        assertTrue(writes.get(0).deadline().startsWith("2026-11-29T16:00"));
    }

    @Test
    void reportFlow_checkboxUsesOnlyBoundContacts() {
        String raw = """
                {"nodes":[
                  {"id":"unit","label":"所属单位应急领导小组","contactId":null},
                  {"id":"duty","label":"公司应急值班室","contactId":93},
                  {"id":"groupDuty","label":"集团公司应急值班室","contactId":92}
                ],"edges":[
                  {"id":"unit-duty","source":"unit","target":"duty","reports":[
                    {"id":"phone","kind":"initial","whenLevel":"","limit":{"type":"minutes","minutes":5,"from":"intake"}}
                  ]},
                  {"id":"unit-local","source":"unit","target":"local","reports":[
                    {"id":"written","kind":"initial","whenLevel":"","limit":{"type":"minutes","minutes":60,"from":"intake"}}
                  ]},
                  {"id":"company-group","source":"duty","target":"groupDuty","reports":[
                    {"id":"follow","kind":"followup","whenLevel":"III+","limit":{"type":"minutes","minutes":240,"from":"initial_report"}}
                  ]}
                ]}
                """;
        assertEquals(List.of(93L), InformationReportFlow.contactIds(raw, "initial"));
        assertEquals(List.of(92L), InformationReportFlow.contactIds(raw, "followup"));
    }

    @Test
    void reportFlow_noBranchDoesNotArm() {
        String raw = """
                {"nodes":[
                  {"id":"company","label":"公司应急领导小组","contactId":null,"kind":"step"},
                  {"id":"levelIII","label":"Ⅲ级及以上","contactId":null,"kind":"decision"},
                  {"id":"groupDuty","label":"集团公司应急值班室","contactId":92,"kind":"step"},
                  {"id":"levelIIINo","label":"不向集团报送","contactId":null,"kind":"end"}
                ],"edges":[
                  {"id":"company-level-iii","source":"company","target":"levelIII","side":"down","label":"","reports":[]},
                  {"id":"company-group-duty","source":"levelIII","target":"groupDuty","side":"down","label":"初报 10分钟","reports":[
                    {"id":"phone","kind":"initial","whenLevel":"III+","limit":{"type":"minutes","minutes":10,"from":"intake"}}
                  ]},
                  {"id":"level-iii-no","source":"levelIII","target":"levelIIINo","side":"left","label":"否","reports":[]}
                ]}
                """;
        JSONArray timeline = new JSONArray();
        timeline.add(row("intake", null, "2026-11-29T11:50:00", null));
        List<EmergencyReportClock.Limit> levelFour = InformationReportFlow.limits(raw, "IV", NOW, timeline);
        assertTrue(levelFour.isEmpty());
        List<EmergencyReportClock.Limit> levelThree = InformationReportFlow.limits(raw, "III", NOW, timeline);
        assertEquals(List.of(10L), levelThree.stream().map(EmergencyReportClock.Limit::minutes).toList());
        assertEquals(List.of(92L), InformationReportFlow.contactIds(raw, "initial"));
    }

    private static JSONObject due(String level, String nodeKey, String anchor) {
        JSONObject row = row("report_due", level, "2026-11-29T10:00:00", nodeKey);
        row.put("metricName", "电话报告");
        row.put("limitMinutes", "15");
        row.put("anchor", anchor);
        row.put("deadline", "2026-11-29T10:15:00");
        return row;
    }

    private static JSONObject flow(String item) {
        JSONObject node = new JSONObject();
        JSONArray items = new JSONArray();
        items.add(item);
        node.put("items", items);
        JSONArray nodes = new JSONArray();
        nodes.add(node);
        JSONObject flow = new JSONObject();
        flow.put("nodes", nodes);
        return flow;
    }

    private static JSONObject row(String kind, String level, String at, String nodeKey) {
        JSONObject row = new JSONObject();
        row.put("kind", kind);
        row.put("at", at);
        if (level != null) {
            row.put("level", level);
        }
        if (nodeKey != null) {
            row.put("nodeKey", nodeKey);
        }
        return row;
    }
}
