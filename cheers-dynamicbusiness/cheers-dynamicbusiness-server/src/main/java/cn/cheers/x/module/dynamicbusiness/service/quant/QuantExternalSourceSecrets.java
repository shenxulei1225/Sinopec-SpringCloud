package cn.cheers.x.module.dynamicbusiness.service.quant;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 外部数据源上的令牌怎么合并、怎么给页面看。
 * 负责：空白输入保留原令牌。页面只拿到令牌名称。
 * 不管什么：不决定行情写进哪本目录。
 */
final class QuantExternalSourceSecrets {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<LinkedHashMap<String, String>> MAP_TYPE = new TypeReference<>() {
    };

    private QuantExternalSourceSecrets() {
    }

    /** 采集程序读取的令牌。页面不用这个结果。 */
    static Map<String, String> values(String stored) {
        LinkedHashMap<String, String> kept = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : read(stored).entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isBlank()) {
                kept.put(entry.getKey(), entry.getValue());
            }
        }
        return kept;
    }

    /** 已保存的令牌名称。没有值的名称不出现。 */
    static List<String> names(String stored) {
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, String> entry : read(stored).entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isBlank()) {
                names.add(entry.getKey());
            }
        }
        return names;
    }

    /**
     * 把这次填写合并进已保存的令牌。
     * 某一项没填，保留原来的值。填了新内容就换成新的。
     */
    static String merge(String stored, Map<String, String> incoming) {
        LinkedHashMap<String, String> current = read(stored);
        if (incoming != null) {
            for (Map.Entry<String, String> entry : incoming.entrySet()) {
                String slot = entry.getKey() == null ? "" : entry.getKey().trim();
                if (slot.isEmpty()) {
                    continue;
                }
                String value = entry.getValue();
                if (value == null || value.isBlank()) {
                    continue;
                }
                current.put(slot, value);
            }
        }
        try {
            return JSON.writeValueAsString(current);
        } catch (Exception ex) {
            throw new IllegalStateException("令牌没有写成文本");
        }
    }

    private static LinkedHashMap<String, String> read(String stored) {
        if (stored == null || stored.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            LinkedHashMap<String, String> parsed = JSON.readValue(stored, MAP_TYPE);
            return parsed == null ? new LinkedHashMap<>() : parsed;
        } catch (Exception ex) {
            return new LinkedHashMap<>();
        }
    }
}
