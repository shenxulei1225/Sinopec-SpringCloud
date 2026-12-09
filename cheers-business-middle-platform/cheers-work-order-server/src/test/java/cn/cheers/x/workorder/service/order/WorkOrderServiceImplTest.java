package cn.cheers.x.workorder.service.order;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.workorder.api.dto.WorkOrderCreateReqDTO;
import cn.cheers.x.workorder.dal.dataobject.WorkOrderDO;
import cn.cheers.x.workorder.dal.mysql.WorkOrderMapper;
import cn.cheers.x.workorder.dal.mysql.WorkOrderStepResultMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 工单过程服务不再写人要看的工单。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("WorkOrderService 单元测试")
class WorkOrderServiceImplTest {

    @Mock
    private WorkOrderMapper workOrderMapper;
    @Mock
    private WorkOrderStepResultMapper workOrderStepResultMapper;

    @InjectMocks
    private WorkOrderServiceImpl workOrderService;

    @Test
    @DisplayName("派工不再写旧工单表，也不在这里建目录记录")
    void create_refusesWithoutWriting() {
        assertThrows(ServiceException.class, () -> workOrderService.createFromDispatch(new WorkOrderCreateReqDTO()));
        verify(workOrderMapper, never()).insert(any(WorkOrderDO.class));
        verify(workOrderMapper, never()).updateById(any(WorkOrderDO.class));
    }

    @Test
    @DisplayName("开工不再改旧工单表状态")
    void start_doesNotWriteOldStatus() {
        assertThrows(ServiceException.class, () -> workOrderService.start(100L));
        verify(workOrderMapper, never()).updateById(any(WorkOrderDO.class));
    }

    @Test
    @DisplayName("完工不再改旧工单表状态")
    void complete_doesNotWriteOldStatus() {
        assertThrows(ServiceException.class, () -> workOrderService.complete(100L));
        verify(workOrderMapper, never()).updateById(any(WorkOrderDO.class));
    }
}
