package cn.cheers.x.module.dynamicbusiness.service.operation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 一次业务操作交给条件和效果看的内容。
 *
 * 管什么：这是哪本目录、哪条记录、哪个操作；用户这次提交了什么；记录原来存着什么；效果要写上哪些字段；
 * 默认「删除」时还要连同删掉哪些下级记录。
 * 不管什么：不读库，不写库。原值由调用方读好放进来；下级记录由删除入口按同一删除方式删掉。
 * 禁止：条件往 staged 里写值或登记下级记录。只有效果可以写。
 */
public final class OperationContext {

    private static final String MODEL_ID = "model_id";

    private final String entityTypeCode;
    private final String operationCode;
    private final Long entityId;
    private final Long modelId;
    private final boolean modelChanged;
    private final Map<String, Object> submitted;
    private final Map<String, Object> current;
    private final Map<String, Object> staged = new LinkedHashMap<>();
    private final Map<String, List<Long>> childDeletes = new LinkedHashMap<>();

    /**
     * @param entityId     新建时为空
     * @param modelChanged 修改时换了型号为 true；新建和业务操作为 false
     * @param submitted    默认操作：本次保存的全部字段值；业务操作：用户填的输入（含可编辑字段）
     * @param current      记录原来存着的值；新建时为空表
     */
    public OperationContext(String entityTypeCode, String operationCode, Long entityId, Long modelId,
                            boolean modelChanged, Map<String, Object> submitted, Map<String, Object> current) {
        this.entityTypeCode = entityTypeCode;
        this.operationCode = operationCode;
        this.entityId = entityId;
        this.modelId = modelId;
        this.modelChanged = modelChanged;
        this.submitted = submitted == null ? Map.of() : Collections.unmodifiableMap(submitted);
        this.current = current == null ? Map.of() : Collections.unmodifiableMap(current);
    }

    public String entityTypeCode() {
        return entityTypeCode;
    }

    public String operationCode() {
        return operationCode;
    }

    public Long entityId() {
        return entityId;
    }

    public Long modelId() {
        return modelId;
    }

    public boolean modelChanged() {
        return modelChanged;
    }

    public boolean isCreate() {
        return BusinessOperationCodes.CREATE.equals(operationCode);
    }

    public Map<String, Object> submitted() {
        return submitted;
    }

    public Map<String, Object> current() {
        return current;
    }

    /** 保存后这条记录会是什么样：原值盖上本次提交。 */
    public Map<String, Object> merged() {
        Map<String, Object> merged = new LinkedHashMap<>(current);
        merged.putAll(submitted);
        return merged;
    }

    /**
     * 规则看到的记录字段值。
     * 默认操作看保存后的样子（原值盖上本次提交）；
     * 其它业务操作：效果已写的 staged 优先，其次用户改过的可编辑字段（submitted），再看原值。
     * model_id 取这条记录的型号。
     */
    public Object fieldValue(String fieldCode) {
        if (MODEL_ID.equals(fieldCode)) {
            return modelId;
        }
        if (BusinessOperationCodes.DEFAULTS.contains(operationCode)) {
            return merged().get(fieldCode);
        }
        if (staged.containsKey(fieldCode)) {
            return staged.get(fieldCode);
        }
        if (submitted.containsKey(fieldCode)) {
            return submitted.get(fieldCode);
        }
        return current.get(fieldCode);
    }

    /** 业务操作里用户这次填的某一项（额外输入或可编辑字段编码）。 */
    public Object inputValue(String inputCode) {
        return submitted.get(inputCode);
    }

    /**
     * 规则比较用的文字：空为 ""；关联 {id, name} 取 id；其余去掉首尾空白。
     */
    public static String textOf(Object value) {
        if (value instanceof Map<?, ?> map) {
            return textOf(map.get("id"));
        }
        return value == null ? "" : String.valueOf(value).trim();
    }

    /** 效果决定的字段值，随这次保存一起写入。 */
    public void stage(String fieldCode, Object value) {
        staged.put(fieldCode, value);
    }

    /** 把用户改过的可编辑字段并进 staged，供写回记录。已有 staged 的键不覆盖。 */
    public void mergeEditedFields(Map<String, Object> edited) {
        if (edited == null || edited.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> entry : edited.entrySet()) {
            staged.putIfAbsent(entry.getKey(), entry.getValue());
        }
    }

    public Map<String, Object> staged() {
        return Collections.unmodifiableMap(staged);
    }

    /** 默认「删除」：登记这本下级目录里要随本记录一起删掉的记录。同一目录多次登记会合并。 */
    public void stageChildDelete(String catalog, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        childDeletes.computeIfAbsent(catalog, key -> new ArrayList<>()).addAll(ids);
    }

    /** 下级目录 → 要一起删掉的记录编号。没有登记时为空表。 */
    public Map<String, List<Long>> childDeletes() {
        Map<String, List<Long>> copy = new LinkedHashMap<>();
        childDeletes.forEach((catalog, ids) -> copy.put(catalog, List.copyOf(ids)));
        return Collections.unmodifiableMap(copy);
    }
}
