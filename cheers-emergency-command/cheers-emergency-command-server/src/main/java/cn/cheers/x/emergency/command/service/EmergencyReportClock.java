package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 信息上报的截止时刻。
 *
 * 管什么：预案上有信息报送图时，时限由图上每一条上报决定，不在这里再读步骤。没有这张图时，仍从这一级步骤、启动条件和应急流程图里读已经写明的时长。
 * 不管什么：不看谁打开了指挥页。不改事件阶段。人不在步骤上另填分钟。
 * 禁止：预案没有写时限就编一个默认时长；事件还没上报就写截止。
 */
public final class EmergencyReportClock {

    public static final String OP_ARM = "arm_report_due";
    public static final String OP_ON_TIME = "mark_report_on_time";
    public static final String OP_OVERDUE = "mark_report_overdue";

    /** 从这起事件的上报时刻起算。预案里写的「事件发生后若干分钟」也从这一刻算。 */
    public static final String FROM_INTAKE = "intake";
    /** 预案写明初报之后再报的，从第一次上报起算。 */
    public static final String FROM_INITIAL = "initial_report";
    /** 图上写明接到所属单位报送后再报的，从第一次上报起算。 */
    public static final String FROM_RECEIVED = "received_report";
    /** 图上写明每天几点前。截止就是下一个钟点，不再加一段分钟。 */
    public static final String FROM_DAILY = "daily";

    private static final Pattern AFTER_INITIAL = Pattern.compile("初报后\\s*(\\d+)\\s*个?\\s*小时");
    private static final Pattern MINUTES_IN = Pattern.compile("(\\d+)\\s*分钟内");
    private static final Pattern HOURS_IN = Pattern.compile("(\\d+)\\s*个?\\s*小时内");
    private static final Pattern HOUR_CAP = Pattern.compile("不得超过\\s*(\\d+)\\s*个?\\s*小时");
    private static final Pattern LEVEL_AT_LEAST = Pattern.compile("达到\\s*([ⅠⅡⅢⅣIVXivx1-4]+)级及以上");
    private static final Pattern LEVEL_EXACT = Pattern.compile("达到\\s*([ⅠⅡⅢⅣIVXivx1-4]+)级(?!及)");

    public static final String STATUS_PENDING = "待上报";
    public static final String STATUS_OVERDUE = "已超时";

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private EmergencyReportClock() {
    }

    /**
     * 从预案原文读出的一条报告时限。
     * 只在这起事件的等级适用时才有。分钟和起算都不由人另填。
     */
    public record Limit(String level, String nodeKey, String description, long minutes, String from) {
    }

    /**
     * 要写入这条事件的一条指标。
     * 分钟、起算、截止都落在事件上，之后的判断和界面都读这几个字段。
     */
    public record Write(
            String operation, String level, String nodeKey, String metricName,
            long limitMinutes, String anchor, String deadline, String subject) {
    }

    /** 指挥页要翻译的指标。字段都来自事件上已经写下的记录。 */
    public record Alarm(
            String level, String nodeKey, String metricName, long limitMinutes, String anchor,
            String status, String deadline, Long remainingMinutes) {
    }

    /**
     * 只取这起事件当前等级适用的报告时限。
     * 步骤和启动要求按等级原文。流程图里写了「达到某级及以上」的，按等级高低对上。没写等级的，用在当前等级上。
     * 预警阶段还没有响应等级时，只读预警步骤和没写等级的那几句。
     */
    public static List<Limit> limits(
            Object planSteps, Object warningSteps, Object startRules, Object responseFlow,
            String eventLevel, boolean includeWarning) {
        List<Limit> limits = new ArrayList<>();
        if (includeWarning) {
            collectSteps(asArray(warningSteps), EmergencyCommandFields.LEVEL_WARNING, limits);
        }
        String level = text(eventLevel);
        if (!level.isEmpty() && !EmergencyCommandFields.LEVEL_WARNING.equals(level)) {
            collectSteps(stepsOf(planSteps, level), level, limits);
            collectRule(startRules, level, limits);
        }
        collectFlow(responseFlow, level, includeWarning, limits);
        Map<String, Limit> unique = new LinkedHashMap<>();
        for (Limit limit : limits) {
            unique.putIfAbsent(limit.level() + "\n" + limit.nodeKey(), limit);
        }
        return List.copyOf(unique.values());
    }

    /**
     * 先补还没写下的截止，再对已经能判定的步骤给出按时或超时。
     * 同一轮里先返回截止，调用方按这个顺序写入后，下一次扫描才不会重复。
     */
    public static List<Write> decide(List<Limit> limits, JSONArray timeline, LocalDateTime now) {
        List<Write> writes = new ArrayList<>();
        if (limits == null || now == null) {
            return writes;
        }
        JSONArray rows = EmergencyCommandRecords.read(timeline);
        for (Limit limit : limits) {
            if (alreadyJudged(rows, limit)) {
                continue;
            }
            LocalDateTime deadline = storedDeadline(rows, limit);
            if (deadline == null) {
                deadline = FROM_DAILY.equals(limit.from()) ? dailyMoment(limit.nodeKey()) : null;
                if (deadline == null) {
                    LocalDateTime anchor = anchor(rows, limit);
                    if (anchor == null || limit.minutes() <= 0) {
                        continue;
                    }
                    deadline = anchor.plusMinutes(limit.minutes());
                }
                writes.add(new Write(
                        OP_ARM, limit.level(), limit.nodeKey(), limit.description(),
                        limit.minutes(), limit.from(), stamp(deadline), dueSubject(limit, deadline)));
            }
            LocalDateTime submitted = submittedAt(rows, limit);
            if (submitted != null && !submitted.isAfter(deadline)) {
                writes.add(new Write(
                        OP_ON_TIME, limit.level(), limit.nodeKey(), limit.description(),
                        limit.minutes(), limit.from(), stamp(deadline), onTimeSubject(limit)));
            } else if (now.isAfter(deadline)) {
                writes.add(new Write(
                        OP_OVERDUE, limit.level(), limit.nodeKey(), limit.description(),
                        limit.minutes(), limit.from(), stamp(deadline), overdueSubject(limit, deadline)));
            }
        }
        return writes;
    }

    /**
     * 只列出还没处理的上报提醒。
     * 这一步已经上报，或这一步已经完成，就从列表去掉。脉络里的超时记录仍留着。
     */
    public static List<Alarm> alarms(JSONArray timeline, LocalDateTime now) {
        List<Alarm> alarms = new ArrayList<>();
        JSONArray rows = EmergencyCommandRecords.read(timeline);
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null || !EmergencyCommandRecords.KIND_REPORT_DUE.equals(text(row.get("kind")))) {
                continue;
            }
            String level = text(row.get("level"));
            String nodeKey = text(row.get("nodeKey"));
            if (has(rows, EmergencyCommandRecords.KIND_REPORT_ON_TIME, level, nodeKey)) {
                continue;
            }
            if (submittedAt(rows, new Limit(
                    level, nodeKey, text(row.get("metricName")),
                    storedMinutes(row.get("limitMinutes")), text(row.get("anchor")))) != null) {
                continue;
            }
            boolean overdue = has(rows, EmergencyCommandRecords.KIND_REPORT_OVERDUE, level, nodeKey);
            String deadline = text(row.get("deadline"));
            Long remaining = null;
            if (!overdue && now != null) {
                LocalDateTime at = parseTime(deadline);
                if (at != null) {
                    long minutes = ChronoUnit.MINUTES.between(now, at);
                    remaining = Math.max(minutes, 0);
                }
            }
            alarms.add(new Alarm(
                    level,
                    nodeKey,
                    text(row.get("metricName")),
                    storedMinutes(row.get("limitMinutes")),
                    text(row.get("anchor")),
                    overdue ? STATUS_OVERDUE : STATUS_PENDING,
                    deadline,
                    remaining));
        }
        return alarms;
    }

    private static void collectSteps(JSONArray nodes, String level, List<Limit> limits) {
        if (nodes == null || level.isBlank()) {
            return;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null) {
                continue;
            }
            String nodeKey = text(node.get("nodeKey"));
            if (!nodeKey.isEmpty()) {
                addSentences(level, nodeKey, text(node.get("stepDescription")), limits);
                addSentences(level, nodeKey, text(node.get("detailDescription")), limits);
            }
            collectSteps(node.getJSONArray("children"), level, limits);
        }
    }

    private static void collectRule(Object startRules, String level, List<Limit> limits) {
        JSONArray rules = asArray(startRules);
        if (rules == null) {
            return;
        }
        for (int i = 0; i < rules.size(); i++) {
            JSONObject rule = rules.getJSONObject(i);
            if (rule == null || !level.equals(text(rule.get("level")))) {
                continue;
            }
            addSentences(level, "plan", text(rule.get("condition")), limits);
        }
    }

    private static void collectFlow(Object responseFlow, String eventLevel, boolean includeWarning, List<Limit> limits) {
        JSONObject flow = asObject(responseFlow);
        JSONArray nodes = flow == null ? null : flow.getJSONArray("nodes");
        if (nodes == null) {
            return;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null) {
                continue;
            }
            addFlowSentence(eventLevel, includeWarning, text(node.get("label")), limits);
            JSONArray items = node.getJSONArray("items");
            if (items == null) {
                continue;
            }
            for (int j = 0; j < items.size(); j++) {
                addFlowSentence(eventLevel, includeWarning, text(items.get(j)), limits);
            }
        }
    }

    private static void addFlowSentence(String eventLevel, boolean includeWarning, String sentence, List<Limit> limits) {
        if (sentence.isEmpty() || !mentionsReport(sentence)) {
            return;
        }
        Integer gate = gateRank(sentence);
        boolean atLeast = LEVEL_AT_LEAST.matcher(sentence).find();
        if (gate != null) {
            Integer eventRank = rank(eventLevel);
            if (eventRank == null) {
                return;
            }
            if (atLeast ? eventRank > gate : eventRank.intValue() != gate.intValue()) {
                return;
            }
            addSentences(eventLevel, "plan", sentence, limits);
            return;
        }
        if (!eventLevel.isBlank()) {
            addSentences(eventLevel, "plan", sentence, limits);
        } else if (includeWarning) {
            addSentences(EmergencyCommandFields.LEVEL_WARNING, "plan", sentence, limits);
        }
    }

    private static void addSentences(String level, String nodeKey, String sentence, List<Limit> limits) {
        if (sentence.isEmpty() || !mentionsReport(sentence)) {
            return;
        }
        Matcher initial = AFTER_INITIAL.matcher(sentence);
        if (initial.find()) {
            addLimit(limits, level, nodeKey, clauseAround(sentence, initial.start()), hours(initial.group(1)), FROM_INITIAL);
            return;
        }
        addMatches(limits, level, nodeKey, sentence, MINUTES_IN, 1, FROM_INTAKE);
        addMatches(limits, level, nodeKey, sentence, HOURS_IN, 60, FROM_INTAKE);
        addMatches(limits, level, nodeKey, sentence, HOUR_CAP, 60, FROM_INTAKE);
    }

    private static void addMatches(
            List<Limit> limits, String level, String nodeKey, String sentence, Pattern pattern, int factor, String from) {
        Matcher matcher = pattern.matcher(sentence);
        while (matcher.find()) {
            String clause = clauseAround(sentence, matcher.start());
            if (isDutyWatch(clause)) {
                continue;
            }
            addLimit(limits, level, nodeKey, label(clause), Long.parseLong(matcher.group(1)) * factor, from);
        }
    }

    private static void addLimit(
            List<Limit> limits, String level, String nodeKey, String description, long minutes, String from) {
        if (minutes <= 0 || description.isEmpty()) {
            return;
        }
        String key = "plan".equals(nodeKey) ? "plan-" + minutes + "-" + from : nodeKey + "#" + minutes;
        limits.add(new Limit(level, key, description, minutes, from));
    }

    private static boolean mentionsReport(String sentence) {
        return sentence.contains("报告") || sentence.contains("上报") || sentence.contains("续报") || sentence.contains("初报");
    }

    private static boolean isDutyWatch(String clause) {
        return (clause.contains("值班") || clause.contains("值守") || clause.contains("开机")
                || clause.contains("监控") || clause.contains("畅通") || clause.contains("通讯"))
                && !clause.contains("报告") && !clause.contains("上报");
    }

    private static String clauseAround(String sentence, int index) {
        int start = Math.max(sentence.lastIndexOf('，', index), sentence.lastIndexOf('。', index));
        int endComma = sentence.indexOf('，', index);
        int endStop = sentence.indexOf('。', index);
        int end = sentence.length();
        if (endComma >= 0) {
            end = Math.min(end, endComma);
        }
        if (endStop >= 0) {
            end = Math.min(end, endStop);
        }
        String clause = sentence.substring(start + 1, end).trim();
        return clause.length() > 40 ? clause.substring(0, 40) : clause;
    }

    private static String label(String clause) {
        if (clause.contains("电话")) {
            return "电话报告";
        }
        if (clause.contains("书面")) {
            return "书面报告";
        }
        return clause;
    }

    private static long hours(String raw) {
        return Long.parseLong(raw) * 60;
    }

    private static Integer gateRank(String sentence) {
        Matcher atLeast = LEVEL_AT_LEAST.matcher(sentence);
        if (atLeast.find()) {
            return rank(atLeast.group(1));
        }
        Matcher exact = LEVEL_EXACT.matcher(sentence);
        if (exact.find()) {
            return rank(exact.group(1));
        }
        return null;
    }

    static Integer rank(String level) {
        if (level == null) {
            return null;
        }
        String token = level.trim().toUpperCase().replace("级", "");
        return switch (token) {
            case "I", "Ⅰ", "1" -> 1;
            case "II", "Ⅱ", "2" -> 2;
            case "III", "Ⅲ", "3" -> 3;
            case "IV", "Ⅳ", "4" -> 4;
            default -> null;
        };
    }

    private static JSONArray stepsOf(Object planSteps, String level) {
        JSONObject plan = asObject(planSteps);
        JSONArray methods = plan == null ? null : plan.getJSONArray("methods");
        if (methods == null) {
            return null;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method != null && level.equals(text(method.get("methodKey")))) {
                return method.getJSONArray("stepTree");
            }
        }
        return null;
    }

    private static boolean alreadyJudged(JSONArray rows, Limit limit) {
        return has(rows, EmergencyCommandRecords.KIND_REPORT_ON_TIME, limit.level(), limit.nodeKey())
                || has(rows, EmergencyCommandRecords.KIND_REPORT_OVERDUE, limit.level(), limit.nodeKey());
    }

    private static LocalDateTime storedDeadline(JSONArray rows, Limit limit) {
        JSONObject due = find(rows, EmergencyCommandRecords.KIND_REPORT_DUE, limit.level(), limit.nodeKey());
        return due == null ? null : parseTime(text(due.get("deadline")));
    }

    private static LocalDateTime anchor(JSONArray rows, Limit limit) {
        if (FROM_INITIAL.equals(limit.from()) || FROM_RECEIVED.equals(limit.from())) {
            return earliest(rows, EmergencyCommandRecords.KIND_REPORT, null, null);
        }
        return earliest(rows, EmergencyCommandRecords.KIND_INTAKE, null, null);
    }

    /** 每天几点前的编号，最后一段是这一次钟点。 */
    private static LocalDateTime dailyMoment(String nodeKey) {
        int mark = nodeKey.lastIndexOf(":daily:");
        if (mark < 0) {
            return null;
        }
        try {
            return LocalDateTime.parse(nodeKey.substring(mark + ":daily:".length()), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm"));
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    /** 这一步已经上报或完成，就算这份报告交过。流程图上的时限，同一级有过上报或完成了报告步骤也算。 */
    private static LocalDateTime submittedAt(JSONArray rows, Limit limit) {
        if (limit.nodeKey().startsWith("flow:")) {
            return flowSubmitted(rows, limit);
        }
        String stepKey = limit.nodeKey().contains("#")
                ? limit.nodeKey().substring(0, limit.nodeKey().indexOf('#'))
                : limit.nodeKey();
        LocalDateTime reported = earliest(rows, EmergencyCommandRecords.KIND_REPORT, limit.level(), stepKey);
        if (reported == null) {
            reported = parseTime(EmergencyCommandSteps.currentCompletedAt(rows, limit.level(), stepKey));
        }
        if (reported != null) {
            return reported;
        }
        if (!limit.nodeKey().startsWith("plan-")) {
            return null;
        }
        if (FROM_INITIAL.equals(limit.from())) {
            return reportAfter(rows, earliest(rows, EmergencyCommandRecords.KIND_REPORT, null, null));
        }
        LocalDateTime anyReport = earliest(rows, EmergencyCommandRecords.KIND_REPORT, limit.level(), null);
        return anyReport != null ? anyReport : earliestReportStep(rows, limit.level());
    }

    /**
     * 图上这一条上报，认指挥页已经提交的同一种表。
     * 初报认 nodeKey 为 initial 的提交。续报认 followup。
     * 每天几点前的，只认截止当天、截止时刻之前的那一次。
     */
    private static LocalDateTime flowSubmitted(JSONArray rows, Limit limit) {
        String[] parts = limit.nodeKey().split(":");
        String kind = parts.length > 1 ? parts[1] : "";
        LocalDateTime slot = FROM_DAILY.equals(limit.from()) ? dailyMoment(limit.nodeKey()) : null;
        // 接到所属单位报送后再报：第一次上报是起算点，不能把它自己算成已经报给下一站。
        LocalDateTime received = FROM_RECEIVED.equals(limit.from())
                ? earliest(rows, EmergencyCommandRecords.KIND_REPORT, null, null)
                : null;
        LocalDateTime found = null;
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null || !EmergencyCommandRecords.KIND_REPORT.equals(text(row.get("kind")))) {
                continue;
            }
            String nodeKey = text(row.get("nodeKey"));
            if (!kind.equals(nodeKey) && !limit.nodeKey().equals(nodeKey)) {
                continue;
            }
            LocalDateTime at = parseTime(text(row.get("at")));
            if (at == null) {
                continue;
            }
            if (slot != null && (!at.toLocalDate().equals(slot.toLocalDate()) || at.isAfter(slot))) {
                continue;
            }
            if (received != null && !at.isAfter(received)) {
                continue;
            }
            if (found == null || at.isBefore(found)) {
                found = at;
            }
        }
        return found;
    }

    /** 初报本身不算续报。要有比第一次上报更晚的一次上报。 */
    private static LocalDateTime reportAfter(JSONArray rows, LocalDateTime first) {
        if (first == null) {
            return null;
        }
        LocalDateTime later = null;
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null || !EmergencyCommandRecords.KIND_REPORT.equals(text(row.get("kind")))) {
                continue;
            }
            LocalDateTime at = parseTime(text(row.get("at")));
            if (at != null && at.isAfter(first) && (later == null || at.isBefore(later))) {
                later = at;
            }
        }
        return later;
    }

    private static LocalDateTime earliestReportStep(JSONArray rows, String level) {
        LocalDateTime earliest = null;
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null || !EmergencyCommandRecords.KIND_STEP_COMPLETED.equals(text(row.get("kind")))) {
                continue;
            }
            if (!level.equals(text(row.get("level")))) {
                continue;
            }
            String description = text(row.get("description"));
            if (!mentionsReport(description)) {
                continue;
            }
            LocalDateTime at = parseTime(text(row.get("at")));
            if (at != null && (earliest == null || at.isBefore(earliest))) {
                earliest = at;
            }
        }
        return earliest;
    }

    private static LocalDateTime earliest(JSONArray rows, String kind, String level, String nodeKey) {
        LocalDateTime earliest = null;
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null || !kind.equals(text(row.get("kind")))) {
                continue;
            }
            if (level != null && !level.equals(text(row.get("level")))) {
                continue;
            }
            if (nodeKey != null && !nodeKey.equals(text(row.get("nodeKey")))) {
                continue;
            }
            LocalDateTime at = parseTime(text(row.get("at")));
            if (at != null && (earliest == null || at.isBefore(earliest))) {
                earliest = at;
            }
        }
        return earliest;
    }

    private static boolean has(JSONArray rows, String kind, String level, String nodeKey) {
        return find(rows, kind, level, nodeKey) != null;
    }

    private static JSONObject find(JSONArray rows, String kind, String level, String nodeKey) {
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null) {
                continue;
            }
            if (kind.equals(text(row.get("kind")))
                    && level.equals(text(row.get("level")))
                    && nodeKey.equals(text(row.get("nodeKey")))) {
                return row;
            }
        }
        return null;
    }

    private static long storedMinutes(Object raw) {
        if (raw == null) {
            return 0;
        }
        try {
            long minutes = Long.parseLong(String.valueOf(raw).trim());
            return minutes > 0 ? minutes : 0;
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String dueSubject(Limit limit, LocalDateTime deadline) {
        return limit.description() + "须在 " + DISPLAY.format(deadline) + " 前上报";
    }

    private static String onTimeSubject(Limit limit) {
        return "已按时上报：" + limit.description();
    }

    private static String overdueSubject(Limit limit, LocalDateTime deadline) {
        return "上报超时：" + limit.description() + "，截止 " + DISPLAY.format(deadline) + " 仍未上报";
    }

    private static String stamp(LocalDateTime time) {
        return time.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    static LocalDateTime parseTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim().replace(' ', 'T');
        if (text.length() >= 19) {
            text = text.substring(0, 19);
        }
        try {
            return LocalDateTime.parse(text);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private static JSONArray asArray(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONArray array) {
            return array;
        }
        if (raw instanceof String text && !text.isBlank()) {
            return JSON.parseArray(text);
        }
        return JSON.parseArray(JSON.toJSONString(raw));
    }

    private static JSONObject asObject(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONObject object) {
            return object;
        }
        if (raw instanceof String text && !text.isBlank()) {
            return JSON.parseObject(text);
        }
        return JSON.parseObject(JSON.toJSONString(raw));
    }
}
