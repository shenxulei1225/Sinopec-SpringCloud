package cn.cheers.x.meeting.agent;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 列出这一级应急小组要开会的组员。
 *
 * 管什么：只取召开这场会议的应急小组，按席位上的职务一行。席位上已有人就用那个人。
 * 这场会用集团或公司这一级的领导小组。所属单位那一框不进名单。
 * 还没有人时，查找键是这一格的级别、部门和职务。职务是分管领导、主要负责人或负责人。
 * 不管什么：不创建会议，不发通知，不查人员，不把小组名称当成部门。
 * 禁止：把指挥图上的部门框、办公室、专项小组、现场工作组和所属单位领导小组算进名单；用人事职务名称对人。
 */
public final class PlanMeetingAttendees {

    /**
     * 一个组员席位。
     * dutyName 用来找人员配置里的人。写成「级别、部门、职务」三行。对不上配置时为空。
     * 人员编号空着表示还没选定。部门不在这里，部门是选定人员自己的部门。
     */
    public record Attendee(String post, String dutyName, Long personId) {
    }

    private PlanMeetingAttendees() {
    }

    /**
     * 这一级应急小组的组员。等级空着时用预案里的第一级。这一级没有这种小组时返回空列表。
     */
    public static List<Attendee> list(Object template, String level, Object snapshot) {
        JSONObject plan = asObject(template);
        JSONArray levels = plan == null ? null : plan.getJSONArray("levels");
        if (levels == null || levels.isEmpty()) {
            return List.of();
        }
        JSONObject levelRow = levelRow(levels, level);
        if (levelRow == null) {
            return List.of();
        }
        JSONArray groups = levelRow.getJSONArray("groups");
        if (groups == null) {
            return List.of();
        }
        Map<String, JSONObject> byId = groupsById(groups);
        JSONObject savedRoot = asObject(snapshot);
        List<Attendee> rows = new ArrayList<>();
        for (int index = 0; index < groups.size(); index++) {
            JSONObject group = groups.getJSONObject(index);
            if (group == null || !isMeetingGroup(text(group.get("name")))) {
                continue;
            }
            String tier = tierOfGroup(group, byId);
            if ("所属单位".equals(tier)) {
                continue;
            }
            rows.addAll(seatsOf(group, tier, savedGroup(savedRoot, text(group.get("id")))));
        }
        return rows;
    }

    /**
     * 席位上还没有人时，用这座场站这一格配的人。
     * 正好一个，用这个人。正好两个时用先分配的 A 角。
     * 已经选定的人不改。没有人，或超过两个，仍空着。
     */
    public static List<Attendee> fillUnassigned(List<Attendee> rows, Map<String, List<Long>> holdersByDutyName) {
        List<Attendee> filled = new ArrayList<>();
        for (Attendee row : rows) {
            if (row.personId() != null) {
                filled.add(row);
                continue;
            }
            List<Long> holders = holdersByDutyName == null ? null : holdersByDutyName.get(row.dutyName());
            if (holders != null && (holders.size() == 1 || holders.size() == 2)) {
                filled.add(new Attendee(row.post(), row.dutyName(), holders.get(0)));
                continue;
            }
            filled.add(row);
        }
        return filled;
    }

    private static JSONObject levelRow(JSONArray levels, String level) {
        String wanted = text(level);
        JSONObject first = null;
        for (int index = 0; index < levels.size(); index++) {
            JSONObject row = levels.getJSONObject(index);
            if (row == null || text(row.get("level")).isEmpty()) {
                continue;
            }
            if (first == null) {
                first = row;
            }
            if (!wanted.isEmpty() && wanted.equals(text(row.get("level")))) {
                return row;
            }
        }
        return wanted.isEmpty() ? first : null;
    }

    private static JSONObject savedGroup(JSONObject snapshot, String id) {
        JSONArray groups = snapshot == null ? null : snapshot.getJSONArray("groups");
        if (groups == null || id.isEmpty()) {
            return null;
        }
        for (int index = 0; index < groups.size(); index++) {
            JSONObject group = groups.getJSONObject(index);
            if (group != null && id.equals(text(group.get("id")))) {
                return group;
            }
        }
        return null;
    }

    /**
     * 召开应急首次会议的是集团或公司这一级的领导小组，不是指挥图上的每个框。
     * 所属单位领导小组、办公室、专项小组、现场工作组和部门框都不进名单。
     */
    static boolean isMeetingGroup(String name) {
        if (name.isEmpty() || name.contains("现场") || name.contains("办公室") || name.contains("专项")) {
            return false;
        }
        return name.contains("领导小组") || name.contains("指挥小组");
    }

    /** 每个席位一行。还没选定人时人员编号空着，仍保留这一职务。 */
    private static List<Attendee> seatsOf(JSONObject planned, String tier, JSONObject saved) {
        JSONArray plannedSeats = planned.getJSONArray("seats");
        if (plannedSeats == null || plannedSeats.isEmpty()) {
            return List.of();
        }
        JSONArray savedSeats = saved == null ? null : saved.getJSONArray("seats");
        List<Attendee> rows = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (int index = 0; index < plannedSeats.size(); index++) {
            JSONObject planSeat = plannedSeats.getJSONObject(index);
            JSONObject savedSeat = savedSeats != null && index < savedSeats.size() ? savedSeats.getJSONObject(index) : null;
            String postName = planSeat == null ? "" : text(planSeat.get("postName"));
            String dutyName = lookupKey(
                    tier,
                    planSeat == null ? "" : text(planSeat.get("departmentName")),
                    planSeat == null ? "" : text(planSeat.get("dutyCode")));
            String post = postOf(planSeat == null ? "" : text(planSeat.get("role")), postName);
            List<Long> people = savedSeat == null ? List.of() : ids(savedSeat.get("personIds"));
            if (people.isEmpty()) {
                rows.add(new Attendee(post, dutyName, null));
                continue;
            }
            for (Long personId : people) {
                if (seen.add(personId)) {
                    rows.add(new Attendee(post, dutyName, personId));
                }
            }
        }
        return rows;
    }

    /**
     * 人员配置里的查找键。部门加上分管领导、主要负责人或负责人。
     * 级别用来分清公司的人和所属单位的人。没有部门或不是这三种职务时为空，这一行不另找人。
     */
    static String lookupKey(String tier, String department, String dutyCode) {
        String duty = text(dutyCode);
        String name = text(department);
        if (name.isEmpty() || (!"supervising".equals(duty) && !"manager".equals(duty) && !"deputy".equals(duty))) {
            return "";
        }
        return text(tier) + "\n" + name + "\n" + duty;
    }

    /** 框上写了级别就用。没写就看上级框。现场工作组按公司。预案上原来写的省公司按公司读。 */
    private static String canonicalTier(String raw) {
        if ("集团".equals(raw)) {
            return raw;
        }
        if ("公司".equals(raw) || "省公司".equals(raw)) {
            return "公司";
        }
        if ("所属单位".equals(raw) || "所属公司".equals(raw)) {
            return "所属单位";
        }
        return "";
    }

    /** 框上写了级别就用。没写就看上级框。现场工作组不进会议名单，这里仍按公司。 */
    private static String tierOfGroup(JSONObject group, Map<String, JSONObject> byId) {
        String id = text(group.get("id"));
        for (int step = 0; step < 12 && !id.isEmpty(); step++) {
            JSONObject node = byId.get(id);
            if (node == null) {
                break;
            }
            if ("现场工作组".equals(text(node.get("name")))) {
                return "公司";
            }
            String tier = canonicalTier(text(node.get("orgTier")));
            if (!tier.isEmpty()) {
                return tier;
            }
            id = text(node.get("parentId"));
        }
        return "";
    }

    private static Map<String, JSONObject> groupsById(JSONArray groups) {
        Map<String, JSONObject> byId = new java.util.LinkedHashMap<>();
        for (int index = 0; index < groups.size(); index++) {
            JSONObject group = groups.getJSONObject(index);
            if (group != null && !text(group.get("id")).isEmpty()) {
                byId.put(text(group.get("id")), group);
            }
        }
        return byId;
    }

    private static String postOf(String role, String postName) {
        if (role.isEmpty()) {
            return postName;
        }
        if (postName.isEmpty() || role.equals(postName)) {
            return role;
        }
        return role + " " + postName;
    }

    private static List<Long> ids(Object raw) {
        List<Long> ids = new ArrayList<>();
        if (!(raw instanceof JSONArray array)) {
            return ids;
        }
        for (int index = 0; index < array.size(); index++) {
            Long id = longId(array.get(index));
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static JSONObject asObject(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONObject object) {
            return object;
        }
        if (raw instanceof String text) {
            return text.isBlank() ? null : JSON.parseObject(text);
        }
        return JSON.parseObject(JSON.toJSONString(raw));
    }

    private static Long longId(Object raw) {
        if (raw instanceof Number number) {
            return number.longValue();
        }
        if (raw == null || String.valueOf(raw).isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(raw).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
