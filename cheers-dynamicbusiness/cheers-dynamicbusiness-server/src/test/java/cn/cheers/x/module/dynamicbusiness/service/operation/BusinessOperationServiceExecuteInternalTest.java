package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.tenantcapability.CatalogBusinessEnablementGate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * executeInternal 跳过页面与操作授权；execute 仍要核对。
 */
class BusinessOperationServiceExecuteInternalTest {

    private BusinessOperationQueryService queryService;
    private OperationRuleRegistry ruleRegistry;
    private BusinessOperationLogWriter logWriter;
    private EntityService entityService;
    private OperationAccess operationAccess;
    private CatalogBusinessEnablementGate catalogGate;
    private BusinessOperationService service;

    @BeforeEach
    void setUp() {
        queryService = mock(BusinessOperationQueryService.class);
        ruleRegistry = mock(OperationRuleRegistry.class);
        logWriter = mock(BusinessOperationLogWriter.class);
        entityService = mock(EntityService.class);
        operationAccess = mock(OperationAccess.class);
        catalogGate = mock(CatalogBusinessEnablementGate.class);
        service = new BusinessOperationService();
        ReflectionTestUtils.setField(service, "queryService", queryService);
        ReflectionTestUtils.setField(service, "ruleRegistry", ruleRegistry);
        ReflectionTestUtils.setField(service, "logWriter", logWriter);
        ReflectionTestUtils.setField(service, "entityService", entityService);
        ReflectionTestUtils.setField(service, "operationAccess", operationAccess);
        ReflectionTestUtils.setField(service, "catalogBusinessEnablementGate", catalogGate);
    }

    @Test
    void executeInternal_skipsOperationAccess() {
        BusinessOperationDefinition definition = new BusinessOperationDefinition(
                "alarm", "signal_close", "信号关闭", "alarm_handling_status",
                List.of("未处理"), "已处理", List.of(), List.of(),
                "[]", "[]", "信号关闭", List.of(), "", "");
        when(queryService.find("alarm", "signal_close")).thenReturn(Optional.of(definition));
        EntityRespVO entity = new EntityRespVO();
        entity.setId(9L);
        entity.setBaseFields(Map.of("entityTypeCode", "alarm", "modelId", 1L));
        entity.setCustomFields(Map.of("alarm_handling_status", "未处理"));
        when(entityService.get(9L, "alarm")).thenReturn(entity);

        service.executeInternal("alarm", 9L, "signal_close", Map.of());

        verify(operationAccess, never()).require(any());
        verify(operationAccess, never()).denyReason(any());
        verify(ruleRegistry).checkAll(eq("[]"), any());
        verify(ruleRegistry).applyAll(eq("[]"), any());
        verify(entityService).updateByOperation(any());
        verify(logWriter).appendFromTemplate(eq("alarm"), eq(9L), eq("signal_close"), eq("已处理"),
                eq("信号关闭"), any());
        verify(catalogGate).assertRecord(eq("alarm"), anyLong());
    }
}
