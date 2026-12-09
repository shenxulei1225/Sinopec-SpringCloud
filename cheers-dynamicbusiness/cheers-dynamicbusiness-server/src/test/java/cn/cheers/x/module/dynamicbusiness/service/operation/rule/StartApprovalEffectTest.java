package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.bpm.api.task.BpmProcessInstanceApi;
import cn.cheers.x.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StartApprovalEffectTest {

    @Mock
    private BpmProcessInstanceApi bpmProcessInstanceApi;

    @InjectMocks
    private StartApprovalEffect effect;

    @Test
    void apply_createsProcessAndStagesInstanceId() {
        when(bpmProcessInstanceApi.createProcessInstance(eq(9L), any()))
                .thenReturn(CommonResult.success("proc-1"));
        OperationContext context = new OperationContext(
                "work_permit", "submit", 55L, 3L, false,
                Map.of(), Map.of("name", "动火许可A"));
        OperationRuleParams params = new OperationRuleParams(Map.of(
                "rule", "start_approval",
                "processDefinitionKey", "work-permit-audit",
                "instanceField", "permit_bpm_instance_id"));
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(9L);
            effect.apply(context, params);
        }
        ArgumentCaptor<BpmProcessInstanceCreateReqDTO> captor =
                ArgumentCaptor.forClass(BpmProcessInstanceCreateReqDTO.class);
        verify(bpmProcessInstanceApi).createProcessInstance(eq(9L), captor.capture());
        assertEquals("work-permit-audit", captor.getValue().getProcessDefinitionKey());
        assertEquals("55", captor.getValue().getBusinessKey());
        assertEquals("proc-1", context.staged().get("permit_bpm_instance_id"));
    }
}
