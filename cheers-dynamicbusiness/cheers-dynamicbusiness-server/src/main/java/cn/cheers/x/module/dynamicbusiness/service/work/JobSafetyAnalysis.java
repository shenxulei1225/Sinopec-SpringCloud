package cn.cheers.x.module.dynamicbusiness.service.work;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

/**
 * 这一次许可上的工作安全分析。
 *
 * 管什么：提交前核对每一行都写了步骤、危险和控制。
 * 不管什么：不生成分析，不改许可状态。人在许可上写下分析。
 * 写法：每一行「步骤|危险|控制」。也可以是含 step、hazard、control 的数组。
 */
public final class JobSafetyAnalysis {

    private JobSafetyAnalysis() {
    }

    /**
     * 许可上的工作安全分析能不能提交。
     *
     * @param raw 许可上写下的原文
     * @return 至少有一行把步骤、危险、控制都写了时为 true
     */
    public static boolean hasStepHazardAndControl(Object raw) {
        if (raw == null) {
            return false;
        }
        String text = String.valueOf(raw).trim();
        if (text.isEmpty() || "null".equals(text)) {
            return false;
        }
        if (text.startsWith("[")) {
            return jsonRowsComplete(text);
        }
        return lineRowsComplete(text);
    }

    private static boolean jsonRowsComplete(String text) {
        JSONArray rows;
        try {
            rows = JSON.parseArray(text);
        } catch (RuntimeException ex) {
            return false;
        }
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        boolean any = false;
        for (Object row : rows) {
            if (!(row instanceof JSONObject object)) {
                return false;
            }
            if (blank(object.getString("step"))
                    || blank(object.getString("hazard"))
                    || blank(object.getString("control"))) {
                return false;
            }
            any = true;
        }
        return any;
    }

    private static boolean lineRowsComplete(String text) {
        boolean any = false;
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = trimmed.split("\\|", -1);
            if (parts.length != 3 || blank(parts[0]) || blank(parts[1]) || blank(parts[2])) {
                return false;
            }
            any = true;
        }
        return any;
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
