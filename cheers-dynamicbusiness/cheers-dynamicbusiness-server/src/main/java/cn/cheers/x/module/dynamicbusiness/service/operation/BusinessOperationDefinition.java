package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.util.json.JsonUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业务操作表里的一行。字段含义见 V314 的列注释。
 *
 * @param stateField     推进的状态字段；空表示不看也不改状态
 * @param fromStates     允许发起的当前状态
 * @param toState        做完后的状态；空表示状态不变
 * @param editableFields 用户可改的本记录字段；表单按记录型号算，这里只声明哪些可改、是否必填
 * @param extraInputs    不落在本记录上的额外输入（例如派工说明）
 * @param criteria       条件配置，JSON 数组，见 OperationRuleParams
 * @param effects        效果配置，JSON 数组，见 OperationRuleParams
 * @param deleteMode     只对默认「删除」有意义：空=打删除标记；physical=从库里删掉这一行，下级记录同样删掉
 */
public record BusinessOperationDefinition(
        String entityTypeCode,
        String operationCode,
        String operationName,
        String stateField,
        List<String> fromStates,
        String toState,
        List<EditableField> editableFields,
        List<ExtraInput> extraInputs,
        String criteria,
        String effects,
        String logTemplate,
        List<String> pageCodes,
        String pageAction,
        String deleteMode
) {

    /** 删除方式：从库里删掉这一行。 */
    public static final String DELETE_MODE_PHYSICAL = "physical";

    private static final TypeReference<List<Map<String, Object>>> LIST_TYPE = new TypeReference<>() {
    };

    /** 用户可改的本记录字段。 */
    public record EditableField(String field, boolean required) {
    }

    /** 不写入本记录字段、只给这次操作看的额外输入。 */
    public record ExtraInput(String code, String name, boolean required) {
    }

    public boolean changesState() {
        return !toState.isEmpty();
    }

    public boolean managesState() {
        return !stateField.isEmpty();
    }

    /** 默认「删除」配了物理删除。 */
    public boolean deletesPhysically() {
        return DELETE_MODE_PHYSICAL.equals(deleteMode);
    }

    /** 读 editable_fields 列。空或坏 JSON 当空表。 */
    public static List<EditableField> parseEditableFields(String json) {
        List<EditableField> fields = new ArrayList<>();
        for (Map<String, Object> item : parseObjectList(json)) {
            String field = OperationContext.textOf(item.get("field"));
            if (field.isEmpty()) {
                field = OperationContext.textOf(item.get("code"));
            }
            if (field.isEmpty()) {
                continue;
            }
            fields.add(new EditableField(field, truthy(item.get("required"))));
        }
        return List.copyOf(fields);
    }

    /** 读 extra_inputs 列。也认旧式「编码:名称」逗号串，便于过渡。 */
    public static List<ExtraInput> parseExtraInputs(String jsonOrCsv) {
        if (!StringUtils.hasText(jsonOrCsv)) {
            return List.of();
        }
        String raw = jsonOrCsv.trim();
        if (raw.startsWith("[")) {
            List<ExtraInput> inputs = new ArrayList<>();
            for (Map<String, Object> item : parseObjectList(raw)) {
                String code = OperationContext.textOf(item.get("code"));
                if (code.isEmpty()) {
                    continue;
                }
                String name = OperationContext.textOf(item.get("name"));
                inputs.add(new ExtraInput(code, name.isEmpty() ? code : name, truthy(item.get("required"))));
            }
            return List.copyOf(inputs);
        }
        return parseLegacyCsvInputs(raw);
    }

    /** 「workContent:工作内容,teamId:班组」→ 全部视为必填额外输入。 */
    static List<ExtraInput> parseLegacyCsvInputs(String csv) {
        List<ExtraInput> inputs = new ArrayList<>();
        for (String part : OperationRuleRegistry.split(csv)) {
            int colon = part.indexOf(':');
            String code = colon < 0 ? part : part.substring(0, colon).trim();
            String label = colon < 0 ? part : part.substring(colon + 1).trim();
            if (!code.isEmpty()) {
                inputs.add(new ExtraInput(code, label.isEmpty() ? code : label, true));
            }
        }
        return List.copyOf(inputs);
    }

    private static List<Map<String, Object>> parseObjectList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        List<Map<String, Object>> items = JsonUtils.parseObject(json, LIST_TYPE);
        return items == null ? List.of() : items;
    }

    private static boolean truthy(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        String text = OperationContext.textOf(value);
        return text.isEmpty() || "true".equalsIgnoreCase(text) || "1".equals(text);
    }

    /** 额外输入编码 → 名称，给日志模板替换用。 */
    public Map<String, String> extraInputLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        for (ExtraInput input : extraInputs) {
            labels.put(input.code(), input.name());
        }
        return Collections.unmodifiableMap(labels);
    }
}
