package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 从预案步骤树里取出某一级，并在响应副本上标记完成。
 *
 * 管什么：启动时复制哪一棵树，指挥页完成哪一步。
 * 不管什么：预案原文。完成步骤只改响应上的副本。
 * 禁止：按名称猜测级别。级别只认步骤包里的 methodKey。
 */
public final class EmergencyCommandSteps {

    private EmergencyCommandSteps() {
    }

    /**
     * 取出与研判级别相同的那一棵步骤，并把每一步标成未完成。
     *
     * @return 只含这一级的步骤包；该级别没有步骤时返回 null
     */
    public static JSONObject copyLevel(Object raw, String level) {
        JSONObject pack = asObject(raw);
        if (pack == null || level == null || level.isBlank()) {
            return null;
        }
        JSONArray methods = pack.getJSONArray("methods");
        if (methods == null) {
            return null;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method == null || !level.equals(text(method.get("methodKey")))) {
                continue;
            }
            JSONArray tree = method.getJSONArray("stepTree");
            if (tree == null || tree.isEmpty()) {
                return null;
            }
            JSONArray copy = JSON.parseArray(JSON.toJSONString(tree));
            markOpen(copy);
            JSONObject kept = new JSONObject();
            kept.put("methodKey", level);
            if (method.get("label") != null) {
                kept.put("label", method.get("label"));
            }
            kept.put("stepTree", copy);
            JSONArray one = new JSONArray();
            one.add(kept);
            JSONObject out = new JSONObject();
            Integer version = pack.getInteger("version");
            out.put("version", version == null ? 1 : version);
            out.put("methods", one);
            return out;
        }
        return null;
    }

    /**
     * 预案里每一级的步骤，带子步骤的父级编号。
     * 已启动的那一级带上响应副本里的完成情况。其它级只给查看，完成情况为空。
     */
    public static List<LevelNodes> listLevels(Object planRaw, Object responseRaw, String startedLevel) {
        Map<String, NodeMark> startedStatus = statusByNode(responseRaw);
        JSONObject plan = asObject(planRaw);
        List<LevelNodes> levels = new ArrayList<>();
        if (plan != null) {
            appendLevels(plan.getJSONArray("methods"), startedLevel, startedStatus, levels);
        }
        if (levels.isEmpty()) {
            JSONObject response = asObject(responseRaw);
            if (response != null) {
                appendLevels(response.getJSONArray("methods"), startedLevel, startedStatus, levels);
            }
        }
        return levels;
    }

    /**
     * 预案上用户定义的阶段，顺序就是脉络从前往后的顺序。名称用用户写的，不在这里另起名字。
     */
    public static List<StageDef> listStages(Object raw) {
        JSONObject pack = asObject(raw);
        List<StageDef> stages = new ArrayList<>();
        if (pack == null) {
            return stages;
        }
        JSONArray rows = pack.getJSONArray("stages");
        if (rows == null) {
            return stages;
        }
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null) {
                continue;
            }
            String stageKey = text(row.get(EmergencyCommandFields.STEP_STAGE_KEY));
            String name = text(row.get("name"));
            if (stageKey.isEmpty() || name.isEmpty()) {
                continue;
            }
            stages.add(new StageDef(stageKey, name));
        }
        return stages;
    }

    /**
     * 在响应副本里把指定步骤标为正在执行，并记下开始时间。
     *
     * @return 找不到该步时返回 null。已经完成的步骤保持已完成。
     */
    public static JSONObject begin(Object raw, String nodeKey) {
        JSONObject pack = asObject(raw);
        if (pack == null || nodeKey == null || nodeKey.isBlank()) {
            return null;
        }
        JSONObject copy = JSON.parseObject(JSON.toJSONString(pack));
        if (!markRunning(copy.getJSONArray("methods"), nodeKey)) {
            return null;
        }
        return copy;
    }

    /**
     * 在响应副本里把指定步骤标为已完成。
     *
     * @return 找不到该步时返回 null
     */
    public static JSONObject complete(Object raw, String nodeKey) {
        JSONObject pack = asObject(raw);
        if (pack == null || nodeKey == null || nodeKey.isBlank()) {
            return null;
        }
        JSONObject copy = JSON.parseObject(JSON.toJSONString(pack));
        if (!markDone(copy.getJSONArray("methods"), nodeKey)) {
            return null;
        }
        return copy;
    }

    private static boolean markDone(JSONArray methods, String nodeKey) {
        if (methods == null) {
            return false;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method != null && markDoneNodes(method.getJSONArray("stepTree"), nodeKey)) {
                return true;
            }
        }
        return false;
    }

    private static boolean markRunning(JSONArray methods, String nodeKey) {
        if (methods == null) {
            return false;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method != null && markRunningNodes(method.getJSONArray("stepTree"), nodeKey)) {
                return true;
            }
        }
        return false;
    }

    private static boolean markRunningNodes(JSONArray nodes, String nodeKey) {
        if (nodes == null) {
            return false;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null) {
                continue;
            }
            if (nodeKey.equals(text(node.get("nodeKey")))) {
                if (EmergencyCommandFields.STEP_DONE.equals(text(node.get(EmergencyCommandFields.STEP_RUN_STATUS)))) {
                    return true;
                }
                node.put(EmergencyCommandFields.STEP_RUN_STATUS, EmergencyCommandFields.STEP_RUNNING);
                if (text(node.get(EmergencyCommandFields.STEP_STARTED_AT)).isEmpty()) {
                    node.put(EmergencyCommandFields.STEP_STARTED_AT,
                            LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
                }
                return true;
            }
            if (markRunningNodes(node.getJSONArray("children"), nodeKey)) {
                return true;
            }
        }
        return false;
    }

    private static boolean markDoneNodes(JSONArray nodes, String nodeKey) {
        if (nodes == null) {
            return false;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null) {
                continue;
            }
            if (nodeKey.equals(text(node.get("nodeKey")))) {
                node.put(EmergencyCommandFields.STEP_RUN_STATUS, EmergencyCommandFields.STEP_DONE);
                if (text(node.get(EmergencyCommandFields.STEP_COMPLETED_AT)).isEmpty()) {
                    node.put(EmergencyCommandFields.STEP_COMPLETED_AT,
                            LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
                }
                return true;
            }
            if (markDoneNodes(node.getJSONArray("children"), nodeKey)) {
                return true;
            }
        }
        return false;
    }

    private static void markOpen(JSONArray nodes) {
        if (nodes == null) {
            return;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null) {
                continue;
            }
            if (node.get("nodeKey") != null) {
                node.put(EmergencyCommandFields.STEP_RUN_STATUS, EmergencyCommandFields.STEP_OPEN);
            }
            markOpen(node.getJSONArray("children"));
        }
    }

    private static void appendLevels(
            JSONArray methods, String startedLevel, Map<String, NodeMark> startedStatus, List<LevelNodes> levels) {
        if (methods == null) {
            return;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method == null) {
                continue;
            }
            String level = text(method.get("methodKey"));
            if (level.isEmpty()) {
                continue;
            }
            boolean started = level.equals(startedLevel);
            levels.add(new LevelNodes(
                    level,
                    flattenNodes(method.getJSONArray("stepTree"), null, started ? startedStatus : null)));
        }
    }

    private static List<StepNode> flattenNodes(JSONArray nodes, String parentKey, Map<String, NodeMark> status) {
        List<StepNode> out = new ArrayList<>();
        if (nodes == null) {
            return out;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null || node.get("nodeKey") == null) {
                continue;
            }
            String nodeKey = text(node.get("nodeKey"));
            String ownParent = text(node.get("parentNodeKey"));
            String parent = ownParent.isEmpty() ? parentKey : ownParent;
            String description = text(node.get("stepDescription"));
            int order = node.getIntValue("order");
            if (order <= 0) {
                order = i + 1;
            }
            String runStatus = "";
            String completedAt = "";
            String startedAt = "";
            if (status != null) {
                NodeMark mark = status.get(nodeKey);
                runStatus = mark == null ? EmergencyCommandFields.STEP_OPEN : mark.runStatus();
                completedAt = mark == null ? "" : mark.completedAt();
                startedAt = mark == null ? "" : mark.startedAt();
            }
            out.add(new StepNode(
                    nodeKey,
                    parent == null || parent.isEmpty() ? null : parent,
                    description.isEmpty() ? nodeKey : description,
                    order,
                    runStatus,
                    completedAt,
                    startedAt,
                    text(node.get(EmergencyCommandFields.STEP_STAGE_KEY)),
                    text(node.get("reportFormId")),
                    text(node.get("detailDescription"))));
            out.addAll(flattenNodes(node.getJSONArray("children"), nodeKey, status));
        }
        return out;
    }

    private static Map<String, NodeMark> statusByNode(Object raw) {
        Map<String, NodeMark> status = new LinkedHashMap<>();
        JSONObject pack = asObject(raw);
        if (pack == null) {
            return status;
        }
        JSONArray methods = pack.getJSONArray("methods");
        if (methods == null) {
            return status;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method != null) {
                collectStatus(method.getJSONArray("stepTree"), status);
            }
        }
        return status;
    }

    private static void collectStatus(JSONArray nodes, Map<String, NodeMark> status) {
        if (nodes == null) {
            return;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null || node.get("nodeKey") == null) {
                continue;
            }
            String runStatus = text(node.get(EmergencyCommandFields.STEP_RUN_STATUS));
            status.put(text(node.get("nodeKey")), new NodeMark(
                    runStatus.isEmpty() ? EmergencyCommandFields.STEP_OPEN : runStatus,
                    text(node.get(EmergencyCommandFields.STEP_COMPLETED_AT)),
                    text(node.get(EmergencyCommandFields.STEP_STARTED_AT))));
            collectStatus(node.getJSONArray("children"), status);
        }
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

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /**
     * 指挥页展示这份预案的预警、每一级响应步骤、现场处置，以及后期处置步骤。
     * 完成情况按「级别 + 步骤编号」从事件脉络叠上。换级不清空其它级。
     * 后期处置和现场处置都不是响应等级，各单独一列。现场处置不按级别复制。
     */
    public static List<LevelNodes> present(Object planRaw, Object warningRaw, Object timelineRaw) {
        return present(planRaw, warningRaw, null, timelineRaw);
    }

    public static List<LevelNodes> present(
            Object planRaw, Object warningRaw, Object aftermathRaw, Object timelineRaw) {
        return present(planRaw, warningRaw, aftermathRaw, null, timelineRaw);
    }

    public static List<LevelNodes> present(
            Object planRaw, Object warningRaw, Object aftermathRaw, Object onsiteRaw, Object timelineRaw) {
        Map<String, NodeMark> marks = marksFromTimeline(timelineRaw);
        List<LevelNodes> levels = new ArrayList<>();
        JSONArray warning = asArray(warningRaw);
        if (warning != null && !warning.isEmpty()) {
            levels.add(new LevelNodes(
                    EmergencyCommandFields.LEVEL_WARNING,
                    flattenNodes(warning, null, marksFor(marks, EmergencyCommandFields.LEVEL_WARNING))));
        }
        JSONObject plan = asObject(planRaw);
        JSONArray methods = plan == null ? null : plan.getJSONArray("methods");
        if (methods != null) {
            for (int i = 0; i < methods.size(); i++) {
                JSONObject method = methods.getJSONObject(i);
                if (method == null) {
                    continue;
                }
                String level = text(method.get("methodKey"));
                if (level.isEmpty()) {
                    continue;
                }
                levels.add(new LevelNodes(level, flattenNodes(method.getJSONArray("stepTree"), null, marksFor(marks, level))));
            }
        }
        JSONArray onsite = asArray(onsiteRaw);
        if (onsite != null && !onsite.isEmpty()) {
            levels.add(new LevelNodes(
                    EmergencyCommandFields.LEVEL_ONSITE,
                    flattenNodes(onsite, null, marksFor(marks, EmergencyCommandFields.LEVEL_ONSITE))));
        }
        JSONArray aftermath = asArray(aftermathRaw);
        if (aftermath != null && !aftermath.isEmpty()) {
            levels.add(new LevelNodes(
                    EmergencyCommandFields.LEVEL_AFTERMATH,
                    flattenNodes(aftermath, null, marksFor(marks, EmergencyCommandFields.LEVEL_AFTERMATH))));
        }
        return levels;
    }

    /**
     * 这一档是整份响应步骤，不是响应等级。
     * 只认键为 response、名称是「应急响应」或没写名称。I级、II级不算这一档。
     */
    public static boolean isUngradedResponseBucket(String methodKey, String label) {
        if (!EmergencyCommandFields.UNGRADED_RESPONSE.equals(methodKey)) {
            return false;
        }
        String name = label == null ? "" : label.trim();
        return name.isEmpty() || EmergencyCommandFields.UNGRADED_RESPONSE_LABEL.equals(name);
    }

    /**
     * 这份预案的响应步骤是否按等级分成了几档。
     * 写成 I级、II级这种才算分了等级，指挥必须单独选一档。
     * 只有「应急响应」这一档时不分等级，不要求选等级。
     * 不按预案名称猜测。
     */
    public static boolean hasResponseLevels(Object planRaw) {
        JSONObject plan = asObject(planRaw);
        JSONArray methods = plan == null ? null : plan.getJSONArray("methods");
        if (methods == null) {
            return false;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method == null) {
                continue;
            }
            String key = text(method.get("methodKey"));
            if (key.isEmpty() || isUngradedResponseBucket(key, text(method.get("label")))) {
                continue;
            }
            return true;
        }
        return false;
    }

    /**
     * 不分等级时，步骤所在的那一档。
     * 已经分成等级时返回空，不能用这一档代替用户要选的等级。
     */
    public static String ungradedResponseKey(Object planRaw) {
        if (hasResponseLevels(planRaw)) {
            return "";
        }
        JSONObject plan = asObject(planRaw);
        JSONArray methods = plan == null ? null : plan.getJSONArray("methods");
        if (methods == null || methods.size() != 1) {
            return "";
        }
        JSONObject method = methods.getJSONObject(0);
        if (method == null) {
            return "";
        }
        String key = text(method.get("methodKey"));
        if (!isUngradedResponseBucket(key, text(method.get("label")))) {
            return "";
        }
        return key;
    }

    /** 这一级在预案上有步骤。预警阶段用 warning。后期处置不走这里。 */
    public static boolean levelHasSteps(Object planRaw, Object warningRaw, String level) {
        return !nodesOf(planRaw, warningRaw, null, null, level).isEmpty();
    }

    /** 预案这一级里有没有这一步。同名编号在不同级别各算各的。 */
    public static boolean hasStep(Object planRaw, Object warningRaw, String level, String nodeKey) {
        return hasStep(planRaw, warningRaw, null, level, nodeKey);
    }

    public static boolean hasStep(
            Object planRaw, Object warningRaw, Object aftermathRaw, String level, String nodeKey) {
        return hasStep(planRaw, warningRaw, aftermathRaw, null, level, nodeKey);
    }

    public static boolean hasStep(
            Object planRaw, Object warningRaw, Object aftermathRaw, Object onsiteRaw, String level, String nodeKey) {
        return findNode(nodesOf(planRaw, warningRaw, aftermathRaw, onsiteRaw, level), nodeKey) != null;
    }

    /** 这一步挂的信息表。没挂时返回空。 */
    public static String reportFormId(Object planRaw, Object warningRaw, String level, String nodeKey) {
        return reportFormId(planRaw, warningRaw, null, level, nodeKey);
    }

    public static String reportFormId(
            Object planRaw, Object warningRaw, Object aftermathRaw, String level, String nodeKey) {
        return reportFormId(planRaw, warningRaw, aftermathRaw, null, level, nodeKey);
    }

    public static String reportFormId(
            Object planRaw, Object warningRaw, Object aftermathRaw, Object onsiteRaw, String level, String nodeKey) {
        JSONObject node = findNode(nodesOf(planRaw, warningRaw, aftermathRaw, onsiteRaw, level), nodeKey);
        return node == null ? "" : text(node.get("reportFormId"));
    }

    /** 步骤说明。脉络里只存编号，展示时再从预案读这句话。 */
    public static String stepDescription(Object planRaw, Object warningRaw, String level, String nodeKey) {
        return stepDescription(planRaw, warningRaw, null, level, nodeKey);
    }

    public static String stepDescription(
            Object planRaw, Object warningRaw, Object aftermathRaw, String level, String nodeKey) {
        return stepDescription(planRaw, warningRaw, aftermathRaw, null, level, nodeKey);
    }

    public static String stepDescription(
            Object planRaw, Object warningRaw, Object aftermathRaw, Object onsiteRaw, String level, String nodeKey) {
        JSONObject node = findNode(nodesOf(planRaw, warningRaw, aftermathRaw, onsiteRaw, level), nodeKey);
        return node == null ? "" : text(node.get("stepDescription"));
    }

    private static Map<String, NodeMark> marksFromTimeline(Object raw) {
        Map<String, NodeMark> marks = new LinkedHashMap<>();
        JSONArray rows = asArray(raw);
        if (rows == null) {
            return marks;
        }
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null) {
                continue;
            }
            String kind = text(row.get("kind"));
            String level = text(row.get("level"));
            String nodeKey = text(row.get("nodeKey"));
            if (level.isEmpty() || nodeKey.isEmpty()) {
                continue;
            }
            String key = level + "|" + nodeKey;
            NodeMark current = marks.get(key);
            if ("step_started".equals(kind)) {
                if (current != null && EmergencyCommandFields.STEP_DONE.equals(current.runStatus())) {
                    continue;
                }
                String started = current != null && !current.startedAt().isEmpty()
                        ? current.startedAt() : text(row.get("at"));
                marks.put(key, new NodeMark(
                        EmergencyCommandFields.STEP_RUNNING,
                        current == null ? "" : current.completedAt(),
                        started));
            } else if ("step_completed".equals(kind)) {
                String started = current == null ? "" : current.startedAt();
                String completed = current != null && !current.completedAt().isEmpty()
                        ? current.completedAt() : text(row.get("at"));
                marks.put(key, new NodeMark(EmergencyCommandFields.STEP_DONE, completed, started));
            } else if ("step_status".equals(kind)) {
                marks.put(key, markFromChosenStatus(current, text(row.get("runStatus")), text(row.get("at"))));
            }
        }
        return marks;
    }

    /**
     * 这一步现在的状态。没有记录时是未完成。
     * 指挥页改选之后，以最后一次选择为准，不再被更早的完成卡住。
     */
    public static String currentRunStatus(Object timelineRaw, String level, String nodeKey) {
        NodeMark mark = marksFromTimeline(timelineRaw).get(text(level) + "|" + text(nodeKey));
        if (mark == null || mark.runStatus().isEmpty()) {
            return EmergencyCommandFields.STEP_OPEN;
        }
        return mark.runStatus();
    }

    /** 这一步仍是已完成时，返回完成时刻。改回未完成或执行中之后返回空。 */
    public static String currentCompletedAt(Object timelineRaw, String level, String nodeKey) {
        NodeMark mark = marksFromTimeline(timelineRaw).get(text(level) + "|" + text(nodeKey));
        if (mark == null || !EmergencyCommandFields.STEP_DONE.equals(mark.runStatus())) {
            return "";
        }
        return mark.completedAt();
    }

    /** 指挥页改选的状态。未完成清掉完成时刻。执行中和已完成保留已经有的开始时刻。 */
    private static NodeMark markFromChosenStatus(NodeMark current, String chosen, String at) {
        if (EmergencyCommandFields.STEP_RUNNING.equals(chosen)) {
            String started = current != null && !current.startedAt().isEmpty() ? current.startedAt() : at;
            return new NodeMark(EmergencyCommandFields.STEP_RUNNING, "", started);
        }
        if (EmergencyCommandFields.STEP_DONE.equals(chosen)) {
            String started = current == null ? "" : current.startedAt();
            return new NodeMark(EmergencyCommandFields.STEP_DONE, at, started);
        }
        return new NodeMark(EmergencyCommandFields.STEP_OPEN, "", "");
    }

    private static Map<String, NodeMark> marksFor(Map<String, NodeMark> all, String level) {
        Map<String, NodeMark> out = new LinkedHashMap<>();
        String prefix = level + "|";
        for (Map.Entry<String, NodeMark> entry : all.entrySet()) {
            if (entry.getKey().startsWith(prefix)) {
                out.put(entry.getKey().substring(prefix.length()), entry.getValue());
            }
        }
        return out;
    }

    private static JSONArray nodesOf(
            Object planRaw, Object warningRaw, Object aftermathRaw, Object onsiteRaw, String level) {
        if (EmergencyCommandFields.LEVEL_WARNING.equals(level)) {
            JSONArray warning = asArray(warningRaw);
            return warning == null ? new JSONArray() : warning;
        }
        if (EmergencyCommandFields.LEVEL_ONSITE.equals(level)) {
            JSONArray onsite = asArray(onsiteRaw);
            return onsite == null ? new JSONArray() : onsite;
        }
        if (EmergencyCommandFields.LEVEL_AFTERMATH.equals(level)) {
            JSONArray aftermath = asArray(aftermathRaw);
            return aftermath == null ? new JSONArray() : aftermath;
        }
        JSONObject plan = asObject(planRaw);
        JSONArray methods = plan == null ? null : plan.getJSONArray("methods");
        if (methods == null) {
            return new JSONArray();
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method != null && level.equals(text(method.get("methodKey")))) {
                JSONArray tree = method.getJSONArray("stepTree");
                return tree == null ? new JSONArray() : tree;
            }
        }
        return new JSONArray();
    }

    private static JSONObject findNode(JSONArray nodes, String nodeKey) {
        if (nodes == null || nodeKey == null || nodeKey.isBlank()) {
            return null;
        }
        for (int i = 0; i < nodes.size(); i++) {
            JSONObject node = nodes.getJSONObject(i);
            if (node == null) {
                continue;
            }
            if (nodeKey.equals(text(node.get("nodeKey")))) {
                return node;
            }
            JSONObject child = findNode(node.getJSONArray("children"), nodeKey);
            if (child != null) {
                return child;
            }
        }
        return null;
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

    /** 用户在预案上定义的阶段。名称原样显示。 */
    public record StageDef(String stageKey, String name) {
    }

    /** 某一级响应上的步骤。完成情况按级别和步骤编号从事件脉络叠上去。 */
    public record LevelNodes(String level, List<StepNode> nodes) {
    }

    /** 步骤树上的一步。父级编号为空表示这一步在最外层。 */
    public record StepNode(
            String nodeKey,
            String parentNodeKey,
            String description,
            int order,
            String runStatus,
            String completedAt,
            String startedAt,
            String stageKey,
            String reportFormId,
            String detailDescription) {
    }

    private record NodeMark(String runStatus, String completedAt, String startedAt) {
    }
}
