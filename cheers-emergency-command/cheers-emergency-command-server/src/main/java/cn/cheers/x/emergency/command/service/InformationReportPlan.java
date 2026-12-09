package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 预案上的信息上报安排。
 *
 * 管什么：读出每一行的编号、表种、时机、收件方和表单名称，并按表种填这起事件已经有的内容。
 * 不管什么：不决定发给谁、什么时候发。这两项只在预案上。
 * 禁止：安排里没写收件方或表单时补一个。伤亡、原因、已经报送过谁不在这里填。
 * 指挥页勾选时，只能勾这一行已经写下的发送对象。已经发出去的对象从这起事件的脉络里读。
 */
public final class InformationReportPlan {

    public static final String FIELD = EmergencyCommandFields.INFORMATION_REPORTS;
    public static final String SHEET_WARNING = "warning";
    public static final String SHEET_INITIAL = "initial";
    public static final String SHEET_FOLLOWUP = "followup";
    public static final String WARNING_FORM = "潜在突发事件预警信息通知单";

    private static final Pattern CLOCK = Pattern.compile("\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}");

    private InformationReportPlan() {
    }

    /**
     * 预案上已经写下的信息上报。没有这一项时是空列表，页面说明还没有安排。
     * 写了但不是一行一行的，读不出来就拒绝。
     */
    public static List<Row> read(Object raw) {
        if (raw == null) {
            return List.of();
        }
        Object value = raw;
        if (raw instanceof String text) {
            if (text.isBlank()) {
                return List.of();
            }
            try {
                value = JSON.parse(text);
            } catch (RuntimeException failure) {
                throw new ServiceException(400, "信息上报安排读不出来");
            }
        }
        if (!(value instanceof JSONArray) && !(value instanceof List<?>)) {
            throw new ServiceException(400, "信息上报安排读不出来");
        }
        JSONArray rows = new JSONArray();
        if (value instanceof JSONArray array) {
            rows.addAll(array);
        } else {
            rows.addAll((List<?>) value);
        }
        List<Row> result = new ArrayList<>();
        Set<String> codes = new LinkedHashSet<>();
        for (Object item : rows) {
            if (!(item instanceof Map<?, ?>)) {
                throw new ServiceException(400, "信息上报安排读不出来");
            }
            JSONObject row = item instanceof JSONObject json ? json : copyRow((Map<?, ?>) item);
            Row parsed = rowOf(row);
            if (!codes.add(parsed.code())) {
                throw new ServiceException(400, "信息上报有重复的编号");
            }
            result.add(parsed);
        }
        return List.copyOf(result);
    }

    /**
     * 按表种填已经知道的格子。
     * 预警通知填时间、事由和预警单位。初报、续报填报告时间、发生时间、经过和报告单位。
     * 发生时间对不上年月日时分秒时这一格空着。单位还没定出时单位空着。
     */
    public static Map<String, Object> prefill(String sheet, String now, String occurredAt, String intakeNote, String reportOrg) {
        Map<String, Object> values = new LinkedHashMap<>();
        String note = text(intakeNote);
        String org = text(reportOrg);
        String occurred = clock(occurredAt);
        if (SHEET_WARNING.equals(sheet)) {
            values.put("filled_at", now);
            if (!note.isEmpty()) {
                values.put("warning_reason", note);
            }
            if (!org.isEmpty()) {
                values.put("warning_org", org);
            }
            return values;
        }
        if (SHEET_INITIAL.equals(sheet) || SHEET_FOLLOWUP.equals(sheet)) {
            values.put("report_time", now);
            if (!occurred.isEmpty()) {
                values.put("event_time", occurred);
            }
            if (!note.isEmpty()) {
                values.put("course", note);
            }
            if (!org.isEmpty()) {
                values.put("report_org", org);
            }
            return values;
        }
        throw new ServiceException(400, "信息上报表种不对");
    }

    /** 指挥页上这一行叫什么。 */
    /**
     * 脉络上这一次上报的那一句。
     * 表种在前。时机和已经写明的收件方接在后面。没收件方时不写发给谁。
     */
    public static String sentence(Row row) {
        StringBuilder text = new StringBuilder(sheetLabel(row.sheet()));
        if (!row.whenText().isBlank()) {
            text.append('。').append(row.whenText());
        }
        if (!row.recipients().isEmpty()) {
            text.append("。发给").append(String.join("、", row.recipients()));
        }
        return text.toString();
    }

    /**
     * 这一次勾选的发送对象。必须是预案这一行已经写下的名字。
     * 没勾、或勾了安排里没有的名字，都拒绝。不另造一份名单。
     */
    public static List<String> chosen(List<String> allowed, List<String> requested) {
        if (allowed == null || allowed.isEmpty()) {
            throw new ServiceException(400, "这一次上报还没有写发送对象");
        }
        if (requested == null || requested.isEmpty()) {
            throw new ServiceException(400, "请选择发送对象");
        }
        List<String> picked = new ArrayList<>();
        for (String raw : requested) {
            String name = text(raw);
            if (name.isEmpty() || picked.contains(name)) {
                continue;
            }
            if (!allowed.contains(name)) {
                throw new ServiceException(400, "这个发送对象不在这份预案的信息上报里");
            }
            picked.add(name);
        }
        if (picked.isEmpty()) {
            throw new ServiceException(400, "请选择发送对象");
        }
        return List.copyOf(picked);
    }

    /**
     * 这一行已经发出去的发送对象。
     * 只认脉络里同一次上报（步骤编号对得上）写下的收件方。没写过就是空列表。
     */
    public static List<String> sentNames(Object timelineRaw, String code) {
        JSONArray timeline = timelineOf(timelineRaw);
        List<String> sent = new ArrayList<>();
        String reportCode = text(code);
        for (int i = 0; i < timeline.size(); i++) {
            JSONObject item = timeline.getJSONObject(i);
            if (item == null || !"submit_report".equals(text(item.get("kind")))) {
                continue;
            }
            if (!reportCode.equals(text(item.get("nodeKey")))) {
                continue;
            }
            for (String name : recipients(item.get("recipients"))) {
                if (!sent.contains(name)) {
                    sent.add(name);
                }
            }
        }
        return List.copyOf(sent);
    }

    /**
     * 这一行已经提交过的各次报告，按脉络顺序。
     * 续报可以有多次，每一次单独一条。预警和初报通常只有一条。
     */
    public static List<Submission> submissions(Object timelineRaw, String code) {
        JSONArray timeline = timelineOf(timelineRaw);
        List<Submission> rows = new ArrayList<>();
        String reportCode = text(code);
        for (int i = 0; i < timeline.size(); i++) {
            JSONObject item = timeline.getJSONObject(i);
            if (!matchesReport(item, reportCode)) {
                continue;
            }
            rows.add(new Submission(
                    text(item.get("recordId")),
                    text(item.get("at")),
                    recipients(item.get("recipients"))));
        }
        return List.copyOf(rows);
    }

    /**
     * 打开已经提交的这一次，带回当时填进表里的内容。
     * 对不上这一行、或没有这次记录时返回 null。没有表单内容时是空表，不另填。
     */
    public static Map<String, Object> submittedValues(Object timelineRaw, String code, String recordId) {
        JSONArray timeline = timelineOf(timelineRaw);
        String reportCode = text(code);
        String wanted = text(recordId);
        if (wanted.isEmpty()) {
            return null;
        }
        for (int i = 0; i < timeline.size(); i++) {
            JSONObject item = timeline.getJSONObject(i);
            if (!matchesReport(item, reportCode) || !wanted.equals(text(item.get("recordId")))) {
                continue;
            }
            return formValues(item.get("formData"));
        }
        return null;
    }

    private static boolean matchesReport(JSONObject item, String code) {
        return item != null
                && "submit_report".equals(text(item.get("kind")))
                && code.equals(text(item.get("nodeKey")));
    }

    private static Map<String, Object> formValues(Object raw) {
        if (raw == null) {
            return Map.of();
        }
        Object parsed = raw instanceof String text ? JSON.parse(text) : JSON.parse(JSON.toJSONString(raw));
        if (!(parsed instanceof JSONObject object)) {
            return Map.of();
        }
        Map<String, Object> values = new LinkedHashMap<>();
        for (String key : object.keySet()) {
            values.put(key, object.get(key));
        }
        return values;
    }

    private static JSONArray timelineOf(Object raw) {
        if (raw == null) {
            return new JSONArray();
        }
        if (raw instanceof String text) {
            String trimmed = text.trim();
            if (trimmed.isEmpty()) {
                return new JSONArray();
            }
            if (!trimmed.startsWith("[")) {
                throw new ServiceException(400, "事件脉络读不出来");
            }
            return JSON.parseArray(trimmed);
        }
        Object parsed = JSON.parse(JSON.toJSONString(raw));
        if (!(parsed instanceof JSONArray array)) {
            throw new ServiceException(400, "事件脉络读不出来");
        }
        return array;
    }

    public static String sheetLabel(String sheet) {
        return switch (sheet) {
            case SHEET_WARNING -> "预警通知";
            case SHEET_INITIAL -> "初报";
            case SHEET_FOLLOWUP -> "续报";
            default -> "";
        };
    }

    private static JSONObject copyRow(Map<?, ?> source) {
        JSONObject row = new JSONObject();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            row.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return row;
    }

    private static Row rowOf(JSONObject row) {
        String code = text(row.get("code"));
        String sheet = text(row.get("sheet"));
        if (code.isEmpty()) {
            throw new ServiceException(400, "有一行信息上报没有编号");
        }
        if (sheetLabel(sheet).isEmpty()) {
            throw new ServiceException(400, "信息上报表种不对");
        }
        return new Row(code, sheet, text(row.get("whenText")), recipients(row.get("recipients")), text(row.get("formName")));
    }

    private static List<String> recipients(Object raw) {
        if (raw == null) {
            return List.of();
        }
        if (!(raw instanceof JSONArray) && !(raw instanceof List<?>)) {
            throw new ServiceException(400, "信息上报的收件方读不出来");
        }
        List<?> source = raw instanceof JSONArray array ? array : (List<?>) raw;
        List<String> names = new ArrayList<>();
        for (Object item : source) {
            String name = text(item);
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return List.copyOf(names);
    }

    private static String clock(String raw) {
        String value = text(raw);
        if (!CLOCK.matcher(value).matches() && !value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*")) {
            return "";
        }
        String head = value.length() >= 19 ? value.substring(0, 19) : value;
        return head.replace('T', ' ');
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /**
     * 预案上的一行信息上报。收件方和表单名称没写时就是空的。
     */
    public record Row(String code, String sheet, String whenText, List<String> recipients, String formName) {
    }

    /** 脉络上已经提交的一次报告。收件方是这一次勾选后写下的。 */
    public record Submission(String recordId, String at, List<String> recipients) {
    }
}
