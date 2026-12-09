package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.bpm.api.task.BpmProcessInstanceApi;
import cn.cheers.x.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 发起 Flowable 审批。
 *
 * <p>管什么：业务操作效果 start_approval —— 按 processDefinitionKey 建流程实例，
 * businessKey 为本条记录编号；可选把实例编号写进 instanceField。</p>
 * <p>不管什么：审批通过后的状态迁移（由 BPM 回调调批准/驳回业务操作）。</p>
 * <p>禁止：流程未部署时猜一个本地假审批；绕过 BPM 直接改状态冒充已批。</p>
 */
@Component
public class StartApprovalEffect implements OperationEffect {

    public static final String CODE = "start_approval";

    @Resource
    private BpmProcessInstanceApi bpmProcessInstanceApi;

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public void apply(OperationContext context, OperationRuleParams params) {
        if (context.entityId() == null || context.entityId() <= 0) {
            throw new ServiceException(400, params.message("新建阶段不能发起审批"));
        }
        String processKey = params.text("processDefinitionKey");
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            throw new ServiceException(403, params.message("请先登录"));
        }
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("entityTypeCode", context.entityTypeCode());
        variables.put("entityId", context.entityId());
        variables.put("operationCode", context.operationCode());
        String name = OperationContext.textOf(context.fieldValue("name"));
        if (StringUtils.hasText(name)) {
            variables.put("name", name);
        }
        BpmProcessInstanceCreateReqDTO req = new BpmProcessInstanceCreateReqDTO();
        req.setProcessDefinitionKey(processKey);
        req.setBusinessKey(String.valueOf(context.entityId()));
        req.setVariables(variables);
        String instanceId = bpmProcessInstanceApi.createProcessInstance(userId, req).getCheckedData();
        if (!StringUtils.hasText(instanceId)) {
            throw new ServiceException(500, params.message("发起审批失败：未返回流程实例编号"));
        }
        String instanceField = params.optionalText("instanceField");
        if (StringUtils.hasText(instanceField)) {
            context.stage(instanceField, instanceId);
        }
    }
}
