package cn.cheers.x.module.dynamicbusiness.service.workorder;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogStepRespVO;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 工单目录上的步骤勾选。
 *
 * <p>管什么：把现场作业标准带来的步骤列表，和执行页勾过的步骤，放在同一份 JSON 里。</p>
 * <p>不管什么：开工、完工、工单状态。</p>
 * <p>禁止：没有步骤列表时编一份；把勾选写回旧工单步骤表。</p>
 */
public final class WorkOrderStepChecks {

    private WorkOrderStepChecks() {
    }

    /** 新建时只收下标准里的步骤列表。空则这张工单没有可勾步骤。 */
    public static String initial(String stepsJson) {
        if (!StringUtils.hasText(stepsJson)) {
            return null;
        }
        String trimmed = stepsJson.trim();
        if (!trimmed.startsWith("[")) {
            throw new ServiceException(400, "作业步骤须是步骤列表");
        }
        JSONArray snapshot = JSONUtil.parseArray(trimmed);
        JSONObject bag = new JSONObject();
        bag.set("snapshot", snapshot);
        bag.set("completed", new JSONArray());
        return bag.toString();
    }

    /**
     * 执行页勾了一步。这一步必须已经在步骤列表里。
     * 勾过再勾，只更新这一步的结果。
     */
    public static String markCompleted(Object raw, String stepCode, Object result) {
        JSONObject bag = requireBag(raw);
        JSONArray snapshot = bag.getJSONArray("snapshot");
        if (!containsCode(snapshot, stepCode)) {
            throw new ServiceException(400, "这一步不在这张工单的作业步骤里");
        }
        JSONArray completed = bag.getJSONArray("completed");
        if (completed == null) {
            completed = new JSONArray();
            bag.set("completed", completed);
        }
        JSONObject hit = null;
        for (int i = 0; i < completed.size(); i++) {
            JSONObject row = completed.getJSONObject(i);
            if (row != null && stepCode.equals(row.getStr("code"))) {
                hit = row;
                break;
            }
        }
        if (hit == null) {
            hit = new JSONObject();
            hit.set("code", stepCode);
            completed.add(hit);
        }
        if (result != null) {
            hit.set("result", result);
        }
        return bag.toString();
    }

    /** 执行页用来画出步骤的那一段列表。没有步骤时返回空。 */
    public static String snapshotArrayJson(Object raw) {
        JSONObject bag = bag(raw);
        if (bag == null) {
            return null;
        }
        JSONArray snapshot = bag.getJSONArray("snapshot");
        if (snapshot == null || snapshot.isEmpty()) {
            return null;
        }
        return snapshot.toString();
    }

    /** 已经勾过的步骤。执行页用编码判断勾选框。 */
    public static List<WorkOrderCatalogStepRespVO> completedSteps(Object raw) {
        JSONObject bag = bag(raw);
        List<WorkOrderCatalogStepRespVO> steps = new ArrayList<>();
        if (bag == null) {
            return steps;
        }
        JSONArray completed = bag.getJSONArray("completed");
        if (completed == null) {
            return steps;
        }
        for (int i = 0; i < completed.size(); i++) {
            JSONObject row = completed.getJSONObject(i);
            if (row == null || !StringUtils.hasText(row.getStr("code"))) {
                continue;
            }
            WorkOrderCatalogStepRespVO vo = new WorkOrderCatalogStepRespVO();
            vo.setStepCode(row.getStr("code"));
            vo.setCompleted(true);
            vo.setResultJson(row.get("result"));
            steps.add(vo);
        }
        return steps;
    }

    private static JSONObject requireBag(Object raw) {
        JSONObject bag = bag(raw);
        if (bag == null) {
            throw new ServiceException(400, "这张工单没有作业步骤");
        }
        return bag;
    }

    private static JSONObject bag(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof String text) {
            if (!StringUtils.hasText(text) || !text.trim().startsWith("{")) {
                return null;
            }
            return JSONUtil.parseObj(text);
        }
        if (raw instanceof JSONObject object) {
            return object;
        }
        return JSONUtil.parseObj(raw);
    }

    private static boolean containsCode(JSONArray snapshot, String stepCode) {
        if (snapshot == null) {
            return false;
        }
        for (int i = 0; i < snapshot.size(); i++) {
            JSONObject row = snapshot.getJSONObject(i);
            if (row != null && stepCode.equals(row.getStr("code"))) {
                return true;
            }
        }
        return false;
    }
}
