package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 默认操作：通用表单、导入和远程写入里的新建、修改，在保存前后按目录配置执行的规则。
 *
 * 管什么：
 * 1. 新建、修改保存前：按目录注册编码找到这本目录的默认「新建」「修改」，执行挂在上面的条件和效果；
 *    效果写上的字段按是否专用列分别并回 physicalColumns 或 customFields。目录没有这一行时什么都不做。
 * 2. 修改保存前：由业务操作推进的状态字段，默认「修改」不能改成别的值。
 * 3. 新建保存后：默认「新建」配了记录句子时，留下一行业务操作记录。
 * 4. 删除保存前 / 后：与新建、修改相同，目录可选挂默认「删除」行；没有行就直接打删除标记。
 *    行上可选删除方式（物理删除）和「连同下级记录一起删除」，由删除入口按返回的 DeletePlan 执行。
 * 不管什么：哪本目录要做什么检查。规则只来自业务操作表和已登记的条件、效果。
 * 禁止：在这里按目录编码写分支；找不到配置时补一行默认配置；只把专用列交给规则而丢掉自定义字段。
 */
@Component
public class DefaultOperationRules {

    @Resource
    private BusinessOperationQueryService queryService;
    @Resource
    private OperationRuleRegistry ruleRegistry;
    @Resource
    private StoredRecordReader storedRecordReader;
    @Resource
    private BusinessOperationLogWriter logWriter;

    /**
     * 新建保存前调用。
     *
     * @param physicalColumns 本次要写的专用列；效果写上的专用列字段会并进来
     * @param customFields    抽出专用列之后仍留在实体上的自定义字段；效果写上的非专用列并进来
     * @param dedicatedCodes  本目录专用列字段编码，用来把 staged 键分回两袋
     */
    public void beforeCreate(String entityTypeCode, Long modelId, Map<String, Object> physicalColumns,
                             Map<String, Object> customFields, Set<String> dedicatedCodes) {
        Optional<BusinessOperationDefinition> definition =
                queryService.find(entityTypeCode, BusinessOperationCodes.CREATE);
        if (definition.isEmpty()) {
            return;
        }
        Map<String, Object> submitted = combinedBag(physicalColumns, customFields);
        OperationContext context = new OperationContext(entityTypeCode, BusinessOperationCodes.CREATE,
                null, modelId, false, submitted, Map.of());
        runRules(definition.get(), context, physicalColumns, customFields, dedicatedCodes);
    }

    /**
     * 修改保存前调用。业务操作自己的写入不经过这里（见 EntityService.updateByOperation）。
     *
     * @param modelChanged 这次换了型号
     */
    public void beforeUpdate(String entityTypeCode, Long modelId, Long entityId, boolean modelChanged,
                             Map<String, Object> physicalColumns, Map<String, Object> customFields,
                             Set<String> dedicatedCodes) {
        Set<String> stateFields = queryService.managedStateFields(entityTypeCode);
        Optional<BusinessOperationDefinition> definition =
                queryService.find(entityTypeCode, BusinessOperationCodes.UPDATE);
        if (stateFields.isEmpty() && definition.isEmpty()) {
            return;
        }
        Map<String, Object> stored = storedRecordReader.read(entityTypeCode, entityId);
        Map<String, Object> submitted = combinedBag(physicalColumns, customFields);
        rejectStateChange(stateFields, stored, submitted);
        if (definition.isEmpty()) {
            return;
        }
        OperationContext context = new OperationContext(entityTypeCode, BusinessOperationCodes.UPDATE,
                entityId, modelId, modelChanged, submitted, stored);
        runRules(definition.get(), context, physicalColumns, customFields, dedicatedCodes);
    }

    /** 新建保存成功后调用。默认「新建」配了记录句子才写。 */
    public void afterCreate(String entityTypeCode, Long entityId) {
        queryService.find(entityTypeCode, BusinessOperationCodes.CREATE).ifPresent(definition ->
                logWriter.appendFromTemplate(entityTypeCode, entityId, BusinessOperationCodes.CREATE, "",
                        definition.logTemplate(), Map.of()));
    }

    /**
     * 删除保存前调用。目录没有默认「删除」行时返回 {@link DeletePlan#MARK_DELETED}，调用方照常打删除标记。
     * 有行则核对条件（不满足就拒绝删除），再执行效果。效果写上的字段不落库；
     * 「连同下级记录一起删除」登记的下级记录放进返回值，由调用方按同一删除方式先删。
     *
     * @return 这次删除用哪种方式、要先删掉哪些下级记录
     */
    public DeletePlan beforeDelete(String entityTypeCode, Long modelId, Long entityId) {
        Optional<BusinessOperationDefinition> definition =
                queryService.find(entityTypeCode, BusinessOperationCodes.DELETE);
        if (definition.isEmpty()) {
            return DeletePlan.MARK_DELETED;
        }
        Map<String, Object> stored = storedRecordReader.read(entityTypeCode, entityId);
        OperationContext context = new OperationContext(entityTypeCode, BusinessOperationCodes.DELETE,
                entityId, modelId, false, Map.of(), stored);
        ruleRegistry.checkAll(definition.get().criteria(), context);
        ruleRegistry.applyAll(definition.get().effects(), context);
        return new DeletePlan(definition.get().deletesPhysically(), context.childDeletes());
    }

    /**
     * 一次删除怎么做。
     *
     * @param physical 从库里删掉这一行（含下级记录）；false 时打删除标记
     * @param children 下级目录 → 要先删掉的记录编号；没有下级时为空表
     */
    public record DeletePlan(boolean physical, Map<String, List<Long>> children) {
        /** 目录没有默认「删除」行：只删本记录，打删除标记。 */
        public static final DeletePlan MARK_DELETED = new DeletePlan(false, Map.of());
    }

    /** 删除成功后调用。默认「删除」配了记录句子才写。 */
    public void afterDelete(String entityTypeCode, Long entityId) {
        queryService.find(entityTypeCode, BusinessOperationCodes.DELETE).ifPresent(definition ->
                logWriter.appendFromTemplate(entityTypeCode, entityId, BusinessOperationCodes.DELETE, "",
                        definition.logTemplate(), Map.of()));
    }

    private void runRules(BusinessOperationDefinition definition, OperationContext context,
                          Map<String, Object> physicalColumns, Map<String, Object> customFields,
                          Set<String> dedicatedCodes) {
        ruleRegistry.checkAll(definition.criteria(), context);
        ruleRegistry.applyAll(definition.effects(), context);
        routeStaged(context.staged(), physicalColumns, customFields, dedicatedCodes);
    }

    /** 专用列进 physicalColumns，其余进 customFields。 */
    static void routeStaged(Map<String, Object> staged, Map<String, Object> physicalColumns,
                            Map<String, Object> customFields, Set<String> dedicatedCodes) {
        if (staged == null || staged.isEmpty()) {
            return;
        }
        Set<String> dedicated = dedicatedCodes == null ? Set.of() : dedicatedCodes;
        for (Map.Entry<String, Object> entry : staged.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (dedicated.contains(key) || physicalColumns.containsKey(key)) {
                physicalColumns.put(key, value);
                if (customFields != null) {
                    customFields.remove(key);
                }
            } else if (customFields != null) {
                customFields.put(key, value);
            } else {
                physicalColumns.put(key, value);
            }
        }
    }

    private static Map<String, Object> combinedBag(Map<String, Object> physicalColumns,
                                                      Map<String, Object> customFields) {
        Map<String, Object> bag = new LinkedHashMap<>();
        if (customFields != null) {
            bag.putAll(customFields);
        }
        if (physicalColumns != null) {
            bag.putAll(physicalColumns);
        }
        return bag;
    }

    /** 提交里带了状态字段且和原值不同，就拒绝。带同样的值不算修改。 */
    private static void rejectStateChange(Set<String> stateFields, Map<String, Object> stored,
                                          Map<String, Object> submitted) {
        for (String field : stateFields) {
            if (!submitted.containsKey(field)) {
                continue;
            }
            if (!Objects.equals(text(submitted.get(field)), text(stored.get(field)))) {
                throw new ServiceException(400, "状态只能通过业务操作修改，不能直接编辑");
            }
        }
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }
}
