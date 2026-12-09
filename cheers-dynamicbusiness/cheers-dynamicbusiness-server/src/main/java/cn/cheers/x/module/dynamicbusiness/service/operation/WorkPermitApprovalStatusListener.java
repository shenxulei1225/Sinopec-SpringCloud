package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.cheers.x.bpm.api.event.BpmProcessInstanceStatusEventListener;
import cn.cheers.x.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 作业许可审批结果回调。
 *
 * <p>管什么：流程 work-permit-audit 结束后，按结果调用批准或驳回业务操作（executeInternal）。</p>
 * <p>不管什么：流程怎么画、谁审批、许可字段校验。</p>
 * <p>禁止：回调里直接改 permit_status，绕过业务操作。</p>
 */
@RestController
@Validated
public class WorkPermitApprovalStatusListener extends BpmProcessInstanceStatusEventListener {

    public static final String PROCESS_DEFINITION_KEY = "work-permit-audit";
    public static final String CATALOG = "work_permit";

    private static final String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/work-permit";

    @Resource
    private BusinessOperationService businessOperationService;

    @Override
    protected String getProcessDefinitionKey() {
        return PROCESS_DEFINITION_KEY;
    }

    @Override
    @PostMapping(PREFIX + "/update-audit-status")
    public void onEvent(@RequestBody BpmProcessInstanceStatusEvent event) {
        if (event == null || !StringUtils.hasText(event.getBusinessKey())) {
            return;
        }
        long entityId;
        try {
            entityId = Long.parseLong(event.getBusinessKey().trim());
        } catch (NumberFormatException ex) {
            return;
        }
        Integer status = event.getStatus();
        if (BpmProcessInstanceStatusEnum.APPROVE.getStatus().equals(status)) {
            businessOperationService.executeInternal(CATALOG, entityId, "approve", Map.of());
            return;
        }
        if (BpmProcessInstanceStatusEnum.REJECT.getStatus().equals(status)
                || BpmProcessInstanceStatusEnum.CANCEL.getStatus().equals(status)) {
            businessOperationService.executeInternal(CATALOG, entityId, "reject", Map.of(
                    "remark", StringUtils.hasText(event.getReason()) ? event.getReason() : "审批未通过"));
        }
    }

    /** 供 BPM HTTP 转发探测。 */
    @PostMapping(PREFIX + "/update-audit-status/ping")
    public CommonResult<Boolean> ping() {
        return success(true);
    }
}
