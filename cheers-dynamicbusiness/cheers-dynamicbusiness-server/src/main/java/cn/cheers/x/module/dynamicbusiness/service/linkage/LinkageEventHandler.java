package cn.cheers.x.module.dynamicbusiness.service.linkage;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionReceipt;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionRequest;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionService;
import cn.cheers.x.module.dynamicbusiness.service.event.PlatformEventHandler;
import cn.cheers.x.module.dynamicbusiness.service.event.PlatformEventKinds;
import cn.cheers.x.module.dynamicbusiness.service.event.PlatformEventMessage;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 消息通道把告警事件送到联动之后的入口。
 *
 * <p>事件主题反查联动，再按联动方式里的一对提交标准动作调用。</p>
 * <p>联动实体若另写了业务操作编码与目录，则在动作提交之后再调用业务操作（目标取事件来源实体）。</p>
 * <p>执行方式是人工确认后执行时，只记下等人确认，不立刻提交动作或业务操作。</p>
 * <p>禁止：读取告警记录、扫描全部联动、让告警包直接调用本入口、直接调用设备协议、运行时 ensure 补字段。</p>
 */
@Component
@RequiredArgsConstructor
public class LinkageEventHandler implements PlatformEventHandler {

    private final LinkageRuleQueryService ruleQueryService;
    private final LinkageModeQueryService modeQueryService;
    private final LinkageExecutionService linkageExecutionService;
    private final ActionExecutionService actionExecutionService;
    private final BusinessOperationService businessOperationService;

    @Override
    public boolean supports(String eventKind) {
        return PlatformEventKinds.ALARM_LIFECYCLE.equals(eventKind);
    }

    @Override
    public void handle(PlatformEventMessage event) {
        Map<String, Long> ownership = ownershipIds(event.payload());
        for (EntityDO rule : ruleQueryService.findEnabledAlarmRules(event.eventTopicId(), ownership)) {
            LinkageExecutionStart started = linkageExecutionService.begin(event, rule.getId());
            if (!started.created()) {
                continue;
            }
            if (LinkageExecutionMode.waitForConfirm(LinkageFieldValues.value(rule, LinkageFieldCodes.EXECUTION))) {
                linkageExecutionService.recordWaitingConfirm(started.executionId());
                continue;
            }
            List<LinkagePair> pairs = modeQueryService.findMatchingPairs(
                    rule, event.sourceEntityTypeCode(), event.sourceEntityId());
            boolean ranAction = false;
            if (!pairs.isEmpty()) {
                for (LinkagePair pair : pairs) {
                    submitPair(event, rule.getId(), started.executionId(), pair, ownership);
                }
                ranAction = true;
            }
            boolean ranOperation = maybeExecuteBusinessOperation(event, rule, started.executionId());
            if (!ranAction && !ranOperation) {
                linkageExecutionService.recordNoPairs(started.executionId());
            }
        }
    }

    /**
     * 联动上可选填写业务操作编码与目录。有则对事件来源实体执行一次业务操作。
     * 仍保留动作对提交；两者可并存。
     *
     * @return 是否实际提交了业务操作
     */
    private boolean maybeExecuteBusinessOperation(PlatformEventMessage event, EntityDO rule, long executionId) {
        String operationCode = text(LinkageFieldValues.value(rule, LinkageFieldCodes.OPERATION_CODE));
        if (!StringUtils.hasText(operationCode)) {
            return false;
        }
        String entityType = text(LinkageFieldValues.value(rule, LinkageFieldCodes.OPERATION_ENTITY_TYPE));
        if (!StringUtils.hasText(entityType)) {
            entityType = text(event.sourceEntityTypeCode());
        }
        long entityId = event.sourceEntityId();
        if (!StringUtils.hasText(entityType) || entityId <= 0) {
            linkageExecutionService.recordRejectedItem(executionId, 0L, "联动业务操作缺少目标目录或记录编号");
            return false;
        }
        try {
            businessOperationService.executeInternal(entityType, entityId, operationCode, Map.of());
            // 业务操作没有动作执行编号；pairIndex=0、actionExecutionId=0 表示这条是操作项。
            linkageExecutionService.recordAcceptedItem(executionId, 0L, 0L);
            return true;
        } catch (RuntimeException failure) {
            linkageExecutionService.recordRejectedItem(executionId, 0L, failure.getMessage());
            return false;
        }
    }

    private void submitPair(PlatformEventMessage event, long ruleId, long executionId, LinkagePair pair,
                            Map<String, Long> ownership) {
        try {
            if (pair.targetEquipmentId() <= 0 || pair.actionId() <= 0) {
                throw new ServiceException(400, "联动方式这一对缺少目标和动作");
            }
            ActionExecutionReceipt receipt = actionExecutionService.submit(new ActionExecutionRequest(
                    event.eventId() + ":" + ruleId + ":" + pair.index(),
                    "LINKAGE",
                    "linkage-execution:" + executionId,
                    facilityColumn(ownership),
                    pair.actionId(),
                    LinkageFieldCodes.TARGET_EQUIPMENT,
                    pair.targetEquipmentId(),
                    Map.of()));
            linkageExecutionService.recordAcceptedItem(
                    executionId, pair.index(), receipt.actionExecutionId());
        } catch (RuntimeException failure) {
            linkageExecutionService.recordRejectedItem(executionId, pair.index(), failure.getMessage());
        }
    }

    /** 事件载荷里按声明抄过来的归属。动作表上的场站列只取字段编码 facility_id 的那一栏。 */
    private static Map<String, Long> ownershipIds(Map<String, Object> payload) {
        Map<String, Long> ids = new java.util.LinkedHashMap<>();
        Object raw = payload == null ? null : payload.get("ownership");
        if (raw instanceof List<?> rows) {
            for (Object row : rows) {
                if (!(row instanceof Map<?, ?> map)) {
                    continue;
                }
                Object code = map.get("fieldCode");
                Object id = map.get("id");
                if (code == null || !(id instanceof Number number) || number.longValue() <= 0) {
                    continue;
                }
                ids.put(String.valueOf(code).trim(), number.longValue());
            }
        }
        return ids;
    }

    private static long facilityColumn(Map<String, Long> ownership) {
        Long facility = ownership == null ? null : ownership.get("facility_id");
        return facility == null || facility <= 0 ? 0L : facility;
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
