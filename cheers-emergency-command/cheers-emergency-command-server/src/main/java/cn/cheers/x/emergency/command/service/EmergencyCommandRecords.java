package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 应急事件上的脉络和当前预案状态。
 *
 * 管什么：追加启动、变级、步骤开始、步骤完成、信息上报、进入后期处置、结案和应急指挥小组成立。级别变化只改当前级别。
 * 不管什么：预案原文。步骤正文不写进脉络。
 * 禁止：换级时删掉原级别已经写下的完成和上报，或改写已有记录。
 */
public final class EmergencyCommandRecords {

    public static final String KIND_INTAKE = "intake";
    public static final String KIND_ASSESS = "assess";
    public static final String KIND_AFTERMATH = "enter_aftermath";
    public static final String KIND_START = "start_plan";
    public static final String KIND_LEVEL = "level_change";
    public static final String KIND_STEP_STARTED = "step_started";
    public static final String KIND_STEP_COMPLETED = "step_completed";
    /** 指挥页改选这一步的状态。后一次选择覆盖前面的开始或完成。 */
    public static final String KIND_STEP_STATUS = "step_status";
    public static final String KIND_REPORT = "submit_report";
    /** 这一步的上报截止时刻已经写下。附加栏 deadline、subject。 */
    public static final String KIND_REPORT_DUE = "report_due";
    /** 截止前已经提交了这一步的上报。 */
    public static final String KIND_REPORT_ON_TIME = "report_on_time";
    /** 过了截止还没有这一步的上报。附加栏 deadline、subject。 */
    public static final String KIND_REPORT_OVERDUE = "report_overdue";
    /** 结案。没有附加栏。 */
    public static final String KIND_CLOSE = "close_case";
    /** 确定了一个席位的人员。附加栏 groupName、role，只记改了哪个席位，人员以指挥组名单为准。 */
    public static final String KIND_COMMAND_SEAT = "command_seat";
    /** 以前「成立应急指挥小组」留下的记录。现在不再写入。附加栏 roster 是当时的名单。现场工作组用另一条记录。 */
    public static final String KIND_COMMAND_GROUP = "command_group_formed";
    /** 召开应急会议。会议号在 meetingNo。参会人在事件的应急会议字段上。 */
    public static final String KIND_MEETING = "emergency_meeting";

    private EmergencyCommandRecords() {
    }

    public static JSONArray read(Object raw) {
        JSONArray parsed = asArray(raw);
        if (parsed == null) {
            return new JSONArray();
        }
        return JSON.parseArray(parsed.toJSONString());
    }

    /**
     * 追加一条新记录。已有记录保持原样。
     */
    public static JSONArray append(JSONArray current, String kind, Map<String, String> fields) {
        JSONArray next = read(current);
        JSONObject row = new JSONObject();
        row.put("recordId", UUID.randomUUID().toString());
        row.put("kind", kind);
        row.put("at", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        if (fields != null) {
            for (Map.Entry<String, String> entry : fields.entrySet()) {
                if (entry.getValue() != null && !entry.getValue().isBlank()) {
                    row.put(entry.getKey(), entry.getValue());
                }
            }
        }
        next.add(row);
        return next;
    }

    public static Map<String, String> fields(String... pairs) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            fields.put(pairs[i], pairs[i + 1]);
        }
        return fields;
    }

    public static boolean hasStepRecord(JSONArray timeline, String kind, String level, String nodeKey) {
        JSONArray rows = read(timeline);
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null) {
                continue;
            }
            if (kind.equals(text(row.get("kind")))
                    && level.equals(text(row.get("level")))
                    && nodeKey.equals(text(row.get("nodeKey")))) {
                return true;
            }
        }
        return false;
    }

    public static JSONArray currentState(String planId, String level) {
        JSONObject row = new JSONObject();
        row.put("planId", planId);
        row.put("currentLevel", level);
        row.put("currentStage", "应急响应");
        JSONArray state = new JSONArray();
        state.add(row);
        return state;
    }

    public static String startedAt(Object timelineRaw) {
        JSONArray rows = read(timelineRaw);
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row != null && KIND_START.equals(text(row.get("kind")))) {
                return text(row.get("at"));
            }
        }
        return "";
    }

    private static JSONArray asArray(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONArray array) {
            return array;
        }
        if (raw instanceof String text && !text.isBlank()) {
            String trimmed = text.trim();
            if (trimmed.startsWith("[")) {
                return JSON.parseArray(trimmed);
            }
            return null;
        }
        return JSON.parseArray(JSON.toJSONString(raw));
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
