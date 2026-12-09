package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityUpdateReqVO;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.tenantcapability.CatalogBusinessEnablementGate;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 业务操作的命令侧：用户在页面上点「受理」「派工」这类按钮时，修改一条记录。
 *
 * 管什么：按目录上配置的业务操作，依次核对页面与操作授权、记录所在场站是否开通、当前状态、可编辑字段与额外输入、
 * 已登记的条件；然后执行效果、改状态、保存记录，最后按句子模板留一行业务操作记录。
 * 另提供进程内可信入口 executeInternal，跳过页面与操作授权，只给告警信号写入这类调用方用。
 * 也提供 listAvailable：详情按钮条干跑权限、状态与条件，不写库。
 * 不管什么：新建、修改、删除（默认操作走通用保存）；具体业务规则（写在登记的条件和效果里）。
 * 禁止：在这里按目录编码写分支；转移失败后仍改状态；没有定义时用默认流程代替；
 * 禁止把 executeInternal 暴露给前端 Controller。
 */
@Service
public class BusinessOperationService {

    public static final String DENY_WRONG_STATE = "当前状态不能做";

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 写回时必须留在 baseFields 的身份键；其余 staged 键并进 customFields。 */
    private static final Set<String> BASE_IDENTITY_KEYS = Set.of(
            "entityTypeCode", "modelId", "model_id", "name", "status", "code",
            "facility_id", "domain", "parentId", "parent_id", "description", "guid");

    @Resource
    private BusinessOperationQueryService queryService;
    @Resource
    private OperationRuleRegistry ruleRegistry;
    @Resource
    private BusinessOperationLogWriter logWriter;
    @Resource
    private EntityService entityService;
    @Resource
    private OperationAccess operationAccess;
    @Resource
    private CatalogBusinessEnablementGate catalogBusinessEnablementGate;

    /**
     * 提交一个业务操作（页面入口）。先核对页面与操作授权，再执行。
     *
     * @param entityTypeCode 记录所在目录的底座类型编码
     * @param inputs         用户在弹窗里填的内容：可编辑字段编码 + 额外输入编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void execute(String entityTypeCode, Long entityId, String operationCode, Map<String, Object> inputs) {
        BusinessOperationDefinition definition = requireDefinition(entityTypeCode, operationCode);
        operationAccess.require(definition);
        run(definition, entityTypeCode.trim(), entityId, operationCode.trim(), inputs);
    }

    /**
     * 进程内可信调用：跳过页面与操作授权，只跑状态、输入、条件、效果与写回。
     *
     * <p>不管什么：页面权限、按操作授权（OperationAccess）。</p>
     * <p>禁止：从前端 Controller 暴露；不得作为普通用户按钮入口。</p>
     * <p>仅供告警信号关闭等本进程可信调用方（如 AlarmRecordWriter）使用。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeInternal(String entityTypeCode, Long entityId, String operationCode, Map<String, Object> inputs) {
        BusinessOperationDefinition definition = requireDefinition(entityTypeCode, operationCode);
        run(definition, entityTypeCode.trim(), entityId, operationCode.trim(), inputs);
    }

    /**
     * 详情按钮条：列出非默认业务操作，并干跑权限、状态、条件（不写库）。
     */
    public List<BusinessOperationAvailableItem> listAvailable(String entityTypeCode, Long entityId) {
        String type = requireText(entityTypeCode, "目录编码不能为空");
        EntityRespVO entity = requireEntity(type, entityId);
        Map<String, Object> current = mergedFields(entity);
        List<BusinessOperationAvailableItem> items = new ArrayList<>();
        for (BusinessOperationDefinition definition : queryService.listDefinitions(type)) {
            items.add(evaluateAvailable(definition, entity, current));
        }
        return items;
    }

    private BusinessOperationAvailableItem evaluateAvailable(BusinessOperationDefinition definition,
                                                            EntityRespVO entity,
                                                            Map<String, Object> current) {
        String authDeny = operationAccess.denyReason(definition);
        if (authDeny != null) {
            return disabled(definition, authDeny);
        }
        if (definition.managesState()) {
            Object value = current.get(definition.stateField());
            String status = value == null ? "" : String.valueOf(value).trim();
            if (!definition.fromStates().contains(status)) {
                return disabled(definition, DENY_WRONG_STATE);
            }
        }
        try {
            OperationContext context = new OperationContext(
                    definition.entityTypeCode(), definition.operationCode(), entity.getId(),
                    entity.getModelId(), false, Map.of(), current);
            ruleRegistry.checkAll(definition.criteria(), context);
        } catch (ServiceException ex) {
            String message = StringUtils.hasText(ex.getMessage()) ? ex.getMessage() : DENY_WRONG_STATE;
            return disabled(definition, message);
        }
        return new BusinessOperationAvailableItem(
                definition.operationCode(),
                definition.operationName(),
                true,
                "",
                definition.extraInputs(),
                definition.editableFields(),
                definition.toState());
    }

    private static BusinessOperationAvailableItem disabled(BusinessOperationDefinition definition, String reason) {
        return new BusinessOperationAvailableItem(
                definition.operationCode(),
                definition.operationName(),
                false,
                reason,
                definition.extraInputs(),
                definition.editableFields(),
                definition.toState());
    }

    private BusinessOperationDefinition requireDefinition(String entityTypeCode, String operationCode) {
        String type = requireText(entityTypeCode, "目录编码不能为空");
        String code = requireText(operationCode, "业务操作不能为空");
        if (BusinessOperationCodes.DEFAULTS.contains(code)) {
            throw new ServiceException(400, "新建、修改、删除请走通用保存");
        }
        return queryService.find(type, code)
                .orElseThrow(() -> new ServiceException(400, "这本目录没有配置这个业务操作"));
    }

    private void run(BusinessOperationDefinition definition, String type, Long entityId, String code,
                     Map<String, Object> inputs) {
        EntityRespVO entity = requireEntity(type, entityId);
        Map<String, Object> current = mergedFields(entity);
        requireFromState(definition, current);
        Map<String, Object> body = inputs == null ? Map.of() : inputs;
        Map<String, Object> edited = takeEditableFields(definition, body);
        Map<String, Object> extras = takeExtraInputs(definition, body);

        Map<String, Object> submitted = new LinkedHashMap<>(extras);
        submitted.putAll(edited);
        OperationContext context = new OperationContext(type, code, entityId, entity.getModelId(), false,
                submitted, current);
        ruleRegistry.checkAll(definition.criteria(), context);
        ruleRegistry.applyAll(definition.effects(), context);
        context.mergeEditedFields(edited);

        Map<String, Object> changes = new LinkedHashMap<>(context.staged());
        if (definition.changesState()) {
            changes.put(definition.stateField(), definition.toState());
        }
        if (!changes.isEmpty()) {
            writeRecord(entity, type, changes);
        }
        logWriter.appendFromTemplate(type, entityId, code, definition.toState(), definition.logTemplate(), body);
    }

    private EntityRespVO requireEntity(String type, Long entityId) {
        if (entityId == null || entityId <= 0) {
            throw new ServiceException(400, "记录无效");
        }
        EntityRespVO entity = entityService.get(entityId, type);
        if (entity == null) {
            throw new ServiceException(404, "记录不存在");
        }
        catalogBusinessEnablementGate.assertRecord(type, entityId);
        return entity;
    }

    private static void requireFromState(BusinessOperationDefinition definition, Map<String, Object> current) {
        if (!definition.managesState()) {
            return;
        }
        Object value = current.get(definition.stateField());
        String status = value == null ? "" : String.valueOf(value).trim();
        if (!definition.fromStates().contains(status)) {
            throw new ServiceException(400, DENY_WRONG_STATE);
        }
    }

    /** 只收下声明过的可编辑字段；必填空着就报错。 */
    private static Map<String, Object> takeEditableFields(BusinessOperationDefinition definition,
                                                          Map<String, Object> inputs) {
        Map<String, Object> edited = new LinkedHashMap<>();
        for (BusinessOperationDefinition.EditableField field : definition.editableFields()) {
            Object value = inputs.get(field.field());
            if (field.required() && isBlank(value)) {
                throw new ServiceException(400, "请填写" + field.field());
            }
            if (inputs.containsKey(field.field())) {
                edited.put(field.field(), value);
            }
        }
        return edited;
    }

    /** 只收下声明过的额外输入；必填空着就报错。 */
    private static Map<String, Object> takeExtraInputs(BusinessOperationDefinition definition,
                                                       Map<String, Object> inputs) {
        Map<String, Object> extras = new LinkedHashMap<>();
        for (BusinessOperationDefinition.ExtraInput input : definition.extraInputs()) {
            Object value = inputs.get(input.code());
            if (input.required() && isBlank(value)) {
                throw new ServiceException(400, "请填写" + input.name());
            }
            if (inputs.containsKey(input.code())) {
                extras.put(input.code(), value);
            }
        }
        return extras;
    }

    private static boolean isBlank(Object value) {
        return value == null || !StringUtils.hasText(String.valueOf(value));
    }

    /** 两个字段袋合在一起给条件和效果看。同名键以基础字段为准。 */
    private static Map<String, Object> mergedFields(EntityRespVO entity) {
        Map<String, Object> merged = new LinkedHashMap<>();
        if (entity.getCustomFields() != null) {
            merged.putAll(entity.getCustomFields());
        }
        if (entity.getBaseFields() != null) {
            merged.putAll(entity.getBaseFields());
        }
        return merged;
    }

    /**
     * 按详情整条回写，再盖上这次的修改。
     * 身份键与原先已在 baseFields 里的键留在基础字段；其余 staged 键并进自定义字段。
     * 详情里的时间可能是毫秒，回写前统一成「yyyy-MM-dd HH:mm:ss」。
     */
    private void writeRecord(EntityRespVO current, String type, Map<String, Object> changes) {
        Map<String, Object> base = new LinkedHashMap<>(current.getBaseFields() == null ? Map.of() : current.getBaseFields());
        Map<String, Object> custom = new LinkedHashMap<>(
                current.getCustomFields() == null ? Map.of() : current.getCustomFields());
        base.put("entityTypeCode", type);
        for (String key : new ArrayList<>(base.keySet())) {
            if (key.endsWith("_time") || key.endsWith("Time")) {
                base.put(key, coerceDateTime(base.get(key)));
            }
        }
        // 这次操作没有改业务域。不要把记录上的旧业务域再提交回去，否则和型号上的业务域对不上会被拒绝。
        // 更新时仍按型号抄写业务域。
        if (!changes.containsKey("domain")) {
            base.remove("domain");
        }
        for (Map.Entry<String, Object> entry : changes.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (BASE_IDENTITY_KEYS.contains(key) || base.containsKey(key)) {
                base.put(key, value);
                custom.remove(key);
            } else {
                custom.put(key, value);
                base.remove(key);
            }
        }
        EntityUpdateReqVO req = new EntityUpdateReqVO();
        req.setId(current.getId());
        req.setRegistryCode(type);
        req.setBaseFields(base);
        req.setCustomFields(custom);
        entityService.updateByOperation(req);
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new ServiceException(400, message);
        }
        return value.trim();
    }

    private static Object coerceDateTime(Object value) {
        if (value instanceof String text) {
            String normalized = text.trim().replace('T', ' ');
            if (normalized.length() == 16) {
                normalized = normalized + ":00";
            }
            try {
                return DATE_TIME.format(LocalDateTime.parse(normalized, DATE_TIME));
            } catch (DateTimeParseException ex) {
                return value;
            }
        }
        if (value instanceof LocalDateTime dateTime) {
            return DATE_TIME.format(dateTime);
        }
        if (value instanceof Number number) {
            long millis = number.longValue();
            if (millis < 10_000_000_000L) {
                millis = millis * 1000;
            }
            return DATE_TIME.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()));
        }
        return value;
    }
}
