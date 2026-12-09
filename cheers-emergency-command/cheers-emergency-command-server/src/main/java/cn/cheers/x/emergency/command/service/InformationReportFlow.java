package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 预案上的信息报送图。
 *
 * 管什么：方框是这份预案自己的上报单位。公共卫生和车辆是质安部这一套，其他预案不套。
 * 质量安全环保部同时呈报专项领导小组、纪委办公室和机关其他部门。Ⅱ级再上报公司应急领导小组。
 * 菱形只写情形，不写动作名。
 * 亡人、火灾爆炸不成立时主链照常。成立时主链照走，同时再报集团公司应急值班室，这条记 5 分钟。
 * 其他情形不成立则不执行该条报送，不起分钟。
 * 收件对象是终点框选中的紧急通讯录。
 * 不管什么：不打开表，不代填。没有这张图时，不从步骤说明里另算一份。
 * 禁止：用框上的字充当收件人。也禁止图上没写分钟就补一个分钟数。也不把「越级」当成判断。
 */
public final class InformationReportFlow {

    private static final DateTimeFormatter SLOT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm");

    private InformationReportFlow() {
    }

    /**
     * 这种书面报告要勾选的紧急通讯录。
     * 只收终点框已经选中的记录。框上只有字、没有选中记录的，不出现在可勾选名单里。
     */
    public static List<Long> contactIds(Object raw, String kind) {
        JSONObject graph = asObject(raw);
        if (graph == null || kind == null || kind.isBlank()) {
            return List.of();
        }
        Map<String, Long> byNode = new LinkedHashMap<>();
        JSONArray nodes = graph.getJSONArray("nodes");
        if (nodes != null) {
            for (int i = 0; i < nodes.size(); i++) {
                JSONObject node = nodes.getJSONObject(i);
                if (node == null) {
                    continue;
                }
                long contactId = node.getLongValue("contactId");
                if (contactId > 0) {
                    byNode.put(text(node.get("id")), contactId);
                }
            }
        }
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        JSONArray edges = graph.getJSONArray("edges");
        if (edges == null) {
            return List.of();
        }
        for (int i = 0; i < edges.size(); i++) {
            JSONObject edge = edges.getJSONObject(i);
            if (edge == null || !hasKind(edge.getJSONArray("reports"), kind)) {
                continue;
            }
            Long contactId = byNode.get(text(edge.get("target")));
            if (contactId != null) {
                ids.add(contactId);
            }
        }
        return List.copyOf(ids);
    }

    private static boolean hasKind(JSONArray reports, String kind) {
        if (reports == null) {
            return false;
        }
        for (int i = 0; i < reports.size(); i++) {
            JSONObject report = reports.getJSONObject(i);
            if (report != null && kind.equals(text(report.get("kind")))) {
                return true;
            }
        }
        return false;
    }

    /** 图上至少有一条写了时限的上报。这时超时只读这张图。 */
    public static boolean configured(Object raw) {
        JSONObject graph = asObject(raw);
        if (graph == null) {
            return false;
        }
        JSONArray edges = graph.getJSONArray("edges");
        if (edges == null) {
            return false;
        }
        for (int i = 0; i < edges.size(); i++) {
            JSONObject edge = edges.getJSONObject(i);
            JSONArray reports = edge == null ? null : edge.getJSONArray("reports");
            if (reports != null && !reports.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 按这起事件的等级，取出图上要起算的时限。
     * 每天几点前的，只取下一次还没判定过的钟点。处置结束后才报的，不在这里起分钟。
     * 越级、亡人这类还没有事件标志的，先记在图上，这次不起算。
     */
    public static List<EmergencyReportClock.Limit> limits(
            Object raw, String eventLevel, LocalDateTime now, JSONArray timeline) {
        List<EmergencyReportClock.Limit> limits = new ArrayList<>();
        JSONObject graph = asObject(raw);
        if (graph == null || now == null) {
            return limits;
        }
        JSONArray edges = graph.getJSONArray("edges");
        if (edges == null) {
            return limits;
        }
        String levelKey = eventLevel == null || eventLevel.isBlank() ? "warning" : eventLevel.trim();
        Integer rank = EmergencyReportClock.rank(levelKey);
        JSONArray rows = timeline == null ? new JSONArray() : timeline;
        for (int i = 0; i < edges.size(); i++) {
            JSONObject edge = edges.getJSONObject(i);
            if (edge == null) {
                continue;
            }
            String edgeId = text(edge.get("id"));
            JSONArray reports = edge.getJSONArray("reports");
            if (edgeId.isEmpty() || reports == null) {
                continue;
            }
            for (int j = 0; j < reports.size(); j++) {
                JSONObject report = reports.getJSONObject(j);
                if (report == null || !matches(text(report.get("whenLevel")), rank)) {
                    continue;
                }
                add(limits, rows, levelKey, edgeId, report, now);
            }
        }
        return limits;
    }

    private static void add(
            List<EmergencyReportClock.Limit> limits,
            JSONArray rows,
            String levelKey,
            String edgeId,
            JSONObject report,
            LocalDateTime now) {
        String reportId = text(report.get("id"));
        String kind = text(report.get("kind"));
        JSONObject limit = report.getJSONObject("limit");
        if (reportId.isEmpty() || kind.isEmpty() || limit == null) {
            return;
        }
        String type = text(limit.get("type"));
        if ("minutes".equals(type)) {
            long minutes = limit.getLongValue("minutes");
            String from = text(limit.get("from"));
            if (minutes <= 0 || from.isEmpty()) {
                return;
            }
            String nodeKey = "flow:" + kind + ":" + edgeId + ":" + reportId;
            limits.add(new EmergencyReportClock.Limit(
                    levelKey, nodeKey, description(kind, minutes, from), minutes, from));
            return;
        }
        if ("daily".equals(type)) {
            LocalDateTime slot = nextSlot(limit.getJSONArray("times"), now, rows, levelKey, kind, edgeId, reportId);
            if (slot == null) {
                return;
            }
            String nodeKey = "flow:" + kind + ":" + edgeId + ":" + reportId + ":daily:" + SLOT.format(slot);
            limits.add(new EmergencyReportClock.Limit(
                    levelKey, nodeKey, "每天 " + slot.toLocalTime() + " 前", 0, EmergencyReportClock.FROM_DAILY));
        }
    }

    private static LocalDateTime nextSlot(
            JSONArray times,
            LocalDateTime now,
            JSONArray rows,
            String levelKey,
            String kind,
            String edgeId,
            String reportId) {
        if (times == null || times.isEmpty()) {
            return null;
        }
        List<LocalTime> clocks = new ArrayList<>();
        for (int i = 0; i < times.size(); i++) {
            try {
                clocks.add(LocalTime.parse(text(times.get(i))));
            } catch (DateTimeParseException ex) {
                // 不是钟点的字不参与起算。
            }
        }
        if (clocks.isEmpty()) {
            return null;
        }
        clocks.sort(LocalTime::compareTo);
        LocalDate day = now.toLocalDate();
        for (int step = 0; step < 8; step++) {
            for (LocalTime clock : clocks) {
                LocalDateTime slot = LocalDateTime.of(day, clock);
                if (!slot.isAfter(now)) {
                    continue;
                }
                String nodeKey = "flow:" + kind + ":" + edgeId + ":" + reportId + ":daily:" + SLOT.format(slot);
                if (!judged(rows, levelKey, nodeKey)) {
                    return slot;
                }
            }
            day = day.plusDays(1);
        }
        return null;
    }

    private static boolean matches(String whenLevel, Integer rank) {
        if (whenLevel.isEmpty() || "all".equals(whenLevel)) {
            return true;
        }
        if ("escalate".equals(whenLevel)) {
            return false;
        }
        if (rank == null) {
            return false;
        }
        if ("III+".equals(whenLevel)) {
            return rank <= 3;
        }
        if ("II".equals(whenLevel)) {
            return rank == 2;
        }
        return false;
    }

    private static boolean judged(JSONArray rows, String level, String nodeKey) {
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null || !nodeKey.equals(text(row.get("nodeKey"))) || !level.equals(text(row.get("level")))) {
                continue;
            }
            String kind = text(row.get("kind"));
            if (EmergencyCommandRecords.KIND_REPORT_ON_TIME.equals(kind)
                    || EmergencyCommandRecords.KIND_REPORT_OVERDUE.equals(kind)) {
                return true;
            }
        }
        return false;
    }

    private static String description(String kind, long minutes, String from) {
        String name = switch (kind) {
            case "followup" -> "续报";
            case "final" -> "终报";
            case "escalate" -> "越级报告";
            default -> "初报";
        };
        String start = switch (from) {
            case EmergencyReportClock.FROM_INITIAL -> "从第一次初报起";
            case EmergencyReportClock.FROM_RECEIVED -> "从接到所属单位报送起";
            default -> "从事件上报起";
        };
        return name + " " + minutes + " 分钟内，" + start;
    }

    private static JSONObject asObject(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONObject object) {
            return object;
        }
        if (raw instanceof String text && !text.isBlank()) {
            Object parsed = JSON.parse(text);
            return parsed instanceof JSONObject object ? object : null;
        }
        Object parsed = JSON.parse(JSON.toJSONString(raw));
        return parsed instanceof JSONObject object ? object : null;
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
