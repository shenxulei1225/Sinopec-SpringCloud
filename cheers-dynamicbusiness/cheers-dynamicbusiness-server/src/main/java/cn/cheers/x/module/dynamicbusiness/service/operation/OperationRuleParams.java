package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业务操作上配置的一条规则：选哪条规则，以及这条规则的参数。
 *
 * 配置写在业务操作表的 criteria / effects 两列，是 JSON 数组，每项形如
 * {"rule":"set_now","field":"handle_time"}。所有规则都认三个公共参数：
 * - when：只有记录上这些字段都等于给定值时才执行，例如 {"holder_kind":"内部人员"}；
 * - whenFilled：列出的字段用 fieldValue 看都必须非空，才执行；
 * - message：不满足时给用户看的话；不写就用规则自带的说法。
 * 其余参数由各条规则自己读，缺了必填参数就报配置错误。
 *
 * 禁止：参数缺失时猜一个值。配置不全要让操作失败，把缺口暴露给配置的人。
 */
public final class OperationRuleParams {

    private static final TypeReference<List<Map<String, Object>>> LIST_TYPE = new TypeReference<>() {
    };

    private final Map<String, Object> raw;

    public OperationRuleParams(Map<String, Object> raw) {
        this.raw = raw == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(raw));
    }

    /** 读业务操作表里的一列。空串或空数组表示没有规则。 */
    public static List<OperationRuleParams> parseList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        List<Map<String, Object>> items = JsonUtils.parseObject(json, LIST_TYPE);
        List<OperationRuleParams> rules = new ArrayList<>();
        for (Map<String, Object> item : items == null ? List.<Map<String, Object>>of() : items) {
            rules.add(new OperationRuleParams(item));
        }
        return rules;
    }

    /** 选的是哪条规则。 */
    public String rule() {
        return text("rule");
    }

    /** 必填的文字参数。 */
    public String text(String name) {
        String value = optionalText(name);
        if (value == null) {
            throw configError("缺少参数 " + name);
        }
        return value;
    }

    /** 可选的文字参数，没写返回空。 */
    public String optionalText(String name) {
        String value = OperationContext.textOf(raw.get(name));
        return value.isEmpty() ? null : value;
    }

    /** 开关参数，没写为 false。 */
    public boolean flag(String name) {
        Object value = raw.get(name);
        return value instanceof Boolean bool ? bool : "true".equalsIgnoreCase(OperationContext.textOf(value));
    }

    /** 文字列表参数，没写为空表。 */
    public List<String> textList(String name) {
        Object value = raw.get(name);
        List<String> values = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object item : list) {
                String text = OperationContext.textOf(item);
                if (!text.isEmpty()) {
                    values.add(text);
                }
            }
        } else if (value != null) {
            throw configError("参数 " + name + " 应该是列表");
        }
        return values;
    }

    /** 「编码 → 值」参数，没写为空表。 */
    public Map<String, String> textMap(String name) {
        Object value = raw.get(name);
        Map<String, String> values = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, item) -> values.put(String.valueOf(key).trim(), OperationContext.textOf(item)));
        } else if (value != null) {
            throw configError("参数 " + name + " 应该是「编码:值」");
        }
        return values;
    }

    /** 配置了 message 用配置的，否则用规则自带的说法。 */
    public String message(String defaultMessage) {
        String configured = optionalText("message");
        return configured == null ? defaultMessage : configured;
    }

    /**
     * when 与 whenFilled 都满足才执行；都没写则总是执行。
     * when：字段等于给定值。whenFilled：列出的字段全部非空（看 fieldValue）。
     */
    public boolean applies(OperationContext context) {
        for (Map.Entry<String, String> condition : textMap("when").entrySet()) {
            if (!condition.getValue().equals(OperationContext.textOf(context.fieldValue(condition.getKey())))) {
                return false;
            }
        }
        for (String field : textList("whenFilled")) {
            if (OperationContext.textOf(context.fieldValue(field)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** 配置写错时的报错。带上规则名，方便配置的人找到是哪一条。 */
    public ServiceException configError(String detail) {
        return new ServiceException(400, "业务操作规则配置有误（" + raw.get("rule") + "）：" + detail);
    }
}
