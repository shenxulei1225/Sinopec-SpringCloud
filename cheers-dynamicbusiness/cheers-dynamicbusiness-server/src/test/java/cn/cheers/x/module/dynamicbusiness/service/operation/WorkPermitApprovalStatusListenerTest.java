package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.cheers.x.bpm.enums.task.BpmProcessInstanceStatusEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class WorkPermitApprovalStatusListenerTest {

    @Mock
    private BusinessOperationService businessOperationService;

    @InjectMocks
    private WorkPermitApprovalStatusListener listener;

    @Test
    void approve_callsApproveInternal() {
        BpmProcessInstanceStatusEvent event = new BpmProcessInstanceStatusEvent(this);
        event.setProcessDefinitionKey(WorkPermitApprovalStatusListener.PROCESS_DEFINITION_KEY);
        event.setBusinessKey("42");
        event.setStatus(BpmProcessInstanceStatusEnum.APPROVE.getStatus());
        listener.onApplicationEvent(event);
        verify(businessOperationService).executeInternal(
                eq("work_permit"), eq(42L), eq("approve"), eq(Map.of()));
    }

    @Test
    void reject_callsRejectInternal() {
        BpmProcessInstanceStatusEvent event = new BpmProcessInstanceStatusEvent(this);
        event.setProcessDefinitionKey(WorkPermitApprovalStatusListener.PROCESS_DEFINITION_KEY);
        event.setBusinessKey("7");
        event.setStatus(BpmProcessInstanceStatusEnum.REJECT.getStatus());
        event.setReason("材料不全");
        listener.onApplicationEvent(event);
        verify(businessOperationService).executeInternal(
                eq("work_permit"), eq(7L), eq("reject"), eq(Map.of("remark", "材料不全")));
    }

    @Test
    void otherProcess_ignored() {
        BpmProcessInstanceStatusEvent event = new BpmProcessInstanceStatusEvent(this);
        event.setProcessDefinitionKey("oa_leave");
        event.setBusinessKey("1");
        event.setStatus(BpmProcessInstanceStatusEnum.APPROVE.getStatus());
        listener.onApplicationEvent(event);
        verifyNoInteractions(businessOperationService);
    }
}
