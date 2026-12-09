package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.tenantcapability.CatalogBusinessEnablementGate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * available：按状态与授权标 enabled / disabledReason。
 */
class BusinessOperationAvailableTest {

    private BusinessOperationQueryService queryService;
    private OperationRuleRegistry ruleRegistry;
    private OperationAccess operationAccess;
    private EntityService entityService;
    private CatalogBusinessEnablementGate catalogGate;
    private BusinessOperationService service;

    @BeforeEach
    void setUp() {
        queryService = mock(BusinessOperationQueryService.class);
        ruleRegistry = mock(OperationRuleRegistry.class);
        operationAccess = mock(OperationAccess.class);
        entityService = mock(EntityService.class);
        catalogGate = mock(CatalogBusinessEnablementGate.class);
        service = new BusinessOperationService();
        ReflectionTestUtils.setField(service, "queryService", queryService);
        ReflectionTestUtils.setField(service, "ruleRegistry", ruleRegistry);
        ReflectionTestUtils.setField(service, "operationAccess", operationAccess);
        ReflectionTestUtils.setField(service, "entityService", entityService);
        ReflectionTestUtils.setField(service, "catalogBusinessEnablementGate", catalogGate);
        ReflectionTestUtils.setField(service, "logWriter", mock(BusinessOperationLogWriter.class));
    }

    @Test
    void listAvailable_disablesByStateAndAuth() {
        BusinessOperationDefinition start = def("start", List.of("草稿"), "审批中", List.of("page-a"), "maintain");
        BusinessOperationDefinition close = def("close", List.of("已许可"), "已关闭", List.of("page-a"), "maintain");
        when(queryService.listDefinitions("work_permit")).thenReturn(List.of(start, close));
        EntityRespVO entity = new EntityRespVO();
        entity.setId(3L);
        entity.setBaseFields(Map.of("entityTypeCode", "work_permit", "modelId", 1L));
        entity.setCustomFields(Map.of("permit_status", "草稿"));
        when(entityService.get(3L, "work_permit")).thenReturn(entity);
        when(operationAccess.denyReason(start)).thenReturn(null);
        when(operationAccess.denyReason(close)).thenReturn(OperationAccess.DENY_NO_AUTH);

        List<BusinessOperationAvailableItem> items = service.listAvailable("work_permit", 3L);

        assertEquals(2, items.size());
        assertTrue(items.get(0).enabled());
        assertEquals("", items.get(0).disabledReason());
        assertFalse(items.get(1).enabled());
        assertEquals(OperationAccess.DENY_NO_AUTH, items.get(1).disabledReason());
    }

    @Test
    void listAvailable_wrongStateReason() {
        BusinessOperationDefinition start = def("start", List.of("草稿"), "审批中", List.of("page-a"), "maintain");
        when(queryService.listDefinitions("work_permit")).thenReturn(List.of(start));
        EntityRespVO entity = new EntityRespVO();
        entity.setId(3L);
        entity.setBaseFields(Map.of("modelId", 1L));
        entity.setCustomFields(Map.of("permit_status", "已关闭"));
        when(entityService.get(3L, "work_permit")).thenReturn(entity);
        when(operationAccess.denyReason(start)).thenReturn(null);

        List<BusinessOperationAvailableItem> items = service.listAvailable("work_permit", 3L);

        assertFalse(items.get(0).enabled());
        assertEquals(BusinessOperationService.DENY_WRONG_STATE, items.get(0).disabledReason());
    }

    @Test
    void listAvailable_criteriaFailureUsesMessage() {
        BusinessOperationDefinition start = def("start", List.of("草稿"), "审批中", List.of("page-a"), "maintain");
        when(queryService.listDefinitions("work_permit")).thenReturn(List.of(start));
        EntityRespVO entity = new EntityRespVO();
        entity.setId(3L);
        entity.setBaseFields(Map.of("modelId", 1L));
        entity.setCustomFields(Map.of("permit_status", "草稿"));
        when(entityService.get(3L, "work_permit")).thenReturn(entity);
        when(operationAccess.denyReason(start)).thenReturn(null);
        doThrow(new ServiceException(400, "张三的焊接证已过期"))
                .when(ruleRegistry).checkAll(eq("[]"), any());

        List<BusinessOperationAvailableItem> items = service.listAvailable("work_permit", 3L);

        assertFalse(items.get(0).enabled());
        assertEquals("张三的焊接证已过期", items.get(0).disabledReason());
    }

    private static BusinessOperationDefinition def(String code, List<String> from, String to,
                                                   List<String> pages, String action) {
        return new BusinessOperationDefinition(
                "work_permit", code, code, "permit_status", from, to,
                List.of(), List.of(), "[]", "[]", "", pages, action, "");
    }
}
