package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InformationReportPlanTest {

    @Test
    void missingArrangementStaysEmpty() {
        assertTrue(InformationReportPlan.read(null).isEmpty());
        assertTrue(InformationReportPlan.read("  ").isEmpty());
    }

    @Test
    void sentenceKeepsWrittenRecipientsOnly() {
        List<InformationReportPlan.Row> named = InformationReportPlan.read("""
                [{"code":"initial","sheet":"initial","whenText":"1小时内书面报告","recipients":["集团公司应急值班室"]}]
                """);
        assertEquals("初报。1小时内书面报告。发给集团公司应急值班室", InformationReportPlan.sentence(named.get(0)));
        List<InformationReportPlan.Row> unnamed = InformationReportPlan.read("""
                [{"code":"followup","sheet":"followup","whenText":"每日7:00、17:00"}]
                """);
        assertEquals("续报。每日7:00、17:00", InformationReportPlan.sentence(unnamed.get(0)));
        assertFalse(InformationReportPlan.sentence(unnamed.get(0)).contains("发给"));
    }

    @Test
    void blankRecipientAndFormStayBlank() {
        List<InformationReportPlan.Row> rows = InformationReportPlan.read("""
                [{"code":"initial","sheet":"initial","whenText":"1小时内书面报告"}]
                """);
        assertEquals(1, rows.size());
        assertTrue(rows.get(0).recipients().isEmpty());
        assertEquals("", rows.get(0).formName());
    }

    @Test
    void brokenArrangementIsRejected() {
        assertThrows(ServiceException.class, () -> InformationReportPlan.read("{\"code\":\"initial\"}"));
        assertThrows(ServiceException.class, () -> InformationReportPlan.read("""
                [{"code":"initial","sheet":"phone"}]
                """));
        assertThrows(ServiceException.class, () -> InformationReportPlan.read("""
                [{"code":"initial","sheet":"initial"},{"code":"initial","sheet":"followup"}]
                """));
    }

    @Test
    void chosenRecipientsStayInsideThePlanRow() {
        List<String> allowed = List.of("集团公司应急值班室", "当地安全生产监督部门");
        assertEquals(List.of("当地安全生产监督部门"), InformationReportPlan.chosen(allowed, List.of("当地安全生产监督部门")));
        ServiceException missing = assertThrows(ServiceException.class, () -> InformationReportPlan.chosen(allowed, List.of()));
        assertEquals("请选择发送对象", missing.getMessage());
        ServiceException foreign = assertThrows(ServiceException.class,
                () -> InformationReportPlan.chosen(allowed, List.of("另一家单位")));
        assertEquals("这个发送对象不在这份预案的信息上报里", foreign.getMessage());
        ServiceException blank = assertThrows(ServiceException.class, () -> InformationReportPlan.chosen(List.of(), List.of("集团公司应急值班室")));
        assertEquals("这一次上报还没有写发送对象", blank.getMessage());
    }

    @Test
    void sentNamesReadOnlyThisReport() {
        String timeline = """
                [
                  {"kind":"submit_report","nodeKey":"initial","recipients":["集团公司应急值班室"]},
                  {"kind":"submit_report","nodeKey":"followup","recipients":["当地安全生产监督部门"]},
                  {"kind":"submit_report","nodeKey":"initial","recipients":["当地安全生产监督部门"]}
                ]
                """;
        assertEquals(
                List.of("集团公司应急值班室", "当地安全生产监督部门"),
                InformationReportPlan.sentNames(timeline, "initial"));
        assertEquals(List.of(), InformationReportPlan.sentNames(null, "initial"));
    }

    @Test
    void followupsStaySeparate() {
        String timeline = """
                [
                  {"kind":"submit_report","nodeKey":"followup","recordId":"a","at":"2026-12-08T09:00:00","recipients":["集团公司应急值班室"],"formData":{"course":"第一次"}},
                  {"kind":"submit_report","nodeKey":"followup","recordId":"b","at":"2026-12-08T17:00:00","recipients":["当地安全生产监督部门"],"formData":{"course":"第二次"}},
                  {"kind":"submit_report","nodeKey":"initial","recordId":"c","at":"2026-12-08T08:00:00","recipients":["公司应急值班室"]}
                ]
                """;
        List<InformationReportPlan.Submission> rows = InformationReportPlan.submissions(timeline, "followup");
        assertEquals(2, rows.size());
        assertEquals("a", rows.get(0).recordId());
        assertEquals(List.of("集团公司应急值班室"), rows.get(0).recipients());
        assertEquals("第二次", InformationReportPlan.submittedValues(timeline, "followup", "b").get("course"));
        assertEquals(null, InformationReportPlan.submittedValues(timeline, "followup", "missing"));
    }

    @Test
    void prefillUsesKnownFactsOnly() {
        Map<String, Object> warning = InformationReportPlan.prefill(
                "warning", "2026-12-03 01:00:00", "2026-12-03T00:10:00.000", "管线泄漏", "廊坊公司");
        assertEquals("2026-12-03 01:00:00", warning.get("filled_at"));
        assertEquals("管线泄漏", warning.get("warning_reason"));
        assertEquals("廊坊公司", warning.get("warning_org"));
        assertFalse(warning.containsKey("casualties"));

        Map<String, Object> initial = InformationReportPlan.prefill(
                "initial", "2026-12-03 01:00:00", "不是时间", "管线泄漏", "");
        assertEquals("2026-12-03 01:00:00", initial.get("report_time"));
        assertEquals("管线泄漏", initial.get("course"));
        assertFalse(initial.containsKey("event_time"));
        assertFalse(initial.containsKey("report_org"));
        assertFalse(initial.containsKey("report_to_gov"));
    }
}
