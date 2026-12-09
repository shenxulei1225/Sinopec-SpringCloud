package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionReceipt;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionRequest;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionService;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionStatus;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * invoke_action 效果：配置了 actionId 时向执行动作运行时提交一次 ActionExecutionRequest。
 */
class InvokeActionEffectTest {

    @Test
    void submitsActionExecutionRequestWhenActionIdGiven() {
        ActionExecutionService actionExecutionService = mock(ActionExecutionService.class);
        EntityRepository entityRepository = mock(EntityRepository.class);
        when(actionExecutionService.submit(any())).thenReturn(
                new ActionExecutionReceipt(901L, ActionExecutionStatus.PENDING));

        StandardEffects.InvokeAction effect =
                new StandardEffects.InvokeAction(actionExecutionService, entityRepository);
        OperationContext context = new OperationContext(
                "work_permit", "approve", 55L, 3L, false,
                Map.of(),
                Map.of("facility_id", 9L));
        OperationRuleParams params = new OperationRuleParams(Map.of(
                "rule", "invoke_action",
                "actionId", "42"));

        effect.apply(context, params);

        ArgumentCaptor<ActionExecutionRequest> captor = ArgumentCaptor.forClass(ActionExecutionRequest.class);
        verify(actionExecutionService).submit(captor.capture());
        ActionExecutionRequest request = captor.getValue();
        assertEquals(42L, request.actionId());
        assertEquals("work_permit", request.targetEntityTypeCode());
        assertEquals(55L, request.targetEntityId());
        assertEquals(9L, request.facilityId());
        assertEquals("business_operation", request.callerType());
    }
}
