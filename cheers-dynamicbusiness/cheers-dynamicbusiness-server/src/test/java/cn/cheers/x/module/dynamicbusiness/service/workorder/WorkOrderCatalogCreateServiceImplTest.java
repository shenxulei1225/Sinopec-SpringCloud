package cn.cheers.x.module.dynamicbusiness.service.workorder;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.workorder.dto.WorkOrderCatalogCreateReqDTO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkOrderCatalogCreateServiceImplTest {

    @Mock
    private EntityService entityService;
    @Mock
    private ModelMapper modelMapper;
    @InjectMocks
    private WorkOrderCatalogCreateServiceImpl service;

    @Test
    @DisplayName("消缺写入维修型号，不带工单状态")
    void corrective_writesRepairModelWithoutStatus() {
        ModelDO model = new ModelDO();
        model.setId(5L);
        model.setCode("work_order_repair");
        model.setEntityTypeCode("work_order");
        model.setDomain("维修");
        when(modelMapper.selectByCode("work_order_repair")).thenReturn(model);
        when(entityService.create(any())).thenReturn(77L);

        WorkOrderCatalogCreateReqDTO req = new WorkOrderCatalogCreateReqDTO();
        req.setScope("corrective");
        req.setTitle("漏油");
        req.setAssigneeTeamId(3L);
        req.setFacilityId(9L);
        req.setAssetId(10L);
        req.setAssetTypeCode("pump");

        assertEquals(77L, service.create(req));

        ArgumentCaptor<EntityCreateReqVO> captor = ArgumentCaptor.forClass(EntityCreateReqVO.class);
        verify(entityService).create(captor.capture());
        EntityCreateReqVO create = captor.getValue();
        assertEquals("work_order", create.getRegistryCode());
        assertEquals(5L, create.getBaseFields().get("modelId"));
        assertEquals("漏油", create.getBaseFields().get("name"));
        assertEquals(3L, create.getCustomFields().get("work_order_team"));
        assertFalse(create.getCustomFields().containsKey("work_order_status"));
    }

    @Test
    @DisplayName("没带班组不建单")
    void missingTeam_doesNotCreate() {
        WorkOrderCatalogCreateReqDTO req = new WorkOrderCatalogCreateReqDTO();
        req.setScope("inspection");
        req.setTitle("月检");
        req.setFacilityId(9L);
        assertThrows(ServiceException.class, () -> service.create(req));
        verify(entityService, never()).create(any());
    }

    @Test
    @DisplayName("未知业务域不建单")
    void unknownScope_doesNotCreate() {
        WorkOrderCatalogCreateReqDTO req = new WorkOrderCatalogCreateReqDTO();
        req.setScope("other");
        req.setTitle("月检");
        req.setAssigneeTeamId(3L);
        req.setFacilityId(9L);
        assertThrows(ServiceException.class, () -> service.create(req));
        verify(entityService, never()).create(any());
    }
}
