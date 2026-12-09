package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandCloseReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandIntakeReqVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityModelDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 结案等阶段写入必须走业务操作，不直接改 event_status。
 * 接报缺型号时报错，不 ensure 插入；接报操作失败时撤回刚建的事件。
 */
class EmergencyCommandOperationExecuteTest {

    private DynamicRecordGateway records;
    private EmergencyCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        records = mock(DynamicRecordGateway.class);
        service = new EmergencyCommandServiceImpl();
        ReflectionTestUtils.setField(service, "records", records);
        ReflectionTestUtils.setField(service, "emergencyCommandOrgService", mock(EmergencyCommandOrgService.class));
    }

    @Test
    void intake_rejectsWhenNoWritableModel() {
        when(records.listModels(EmergencyCommandFields.EVENT_CATALOG)).thenReturn(List.of());
        ServiceException error = assertThrows(ServiceException.class, () -> service.intake(intakeReq()));
        assertTrue(error.getMessage().contains("请先开通应急业务并配置预案型号"));
        verify(records, never()).create(anyString(), anyString(), anyString(), anyMap(), anyMap());
    }

    @Test
    void intake_deletesCreatedEventWhenOperationFails() {
        when(records.listModels(anyString())).thenReturn(List.of(model("emergency_event_std")));
        when(records.create(eq(EmergencyCommandFields.EVENT_CATALOG), eq("emergency_event_std"),
                eq("试报"), anyMap(), anyMap())).thenReturn(77L);
        ServiceException failure = new ServiceException(400, "操作条件不满足");
        doThrow(failure).when(records).runOperation(
                eq(EmergencyCommandFields.EVENT_CATALOG), eq(77L), eq("intake"), any());

        ServiceException error = assertThrows(ServiceException.class, () -> service.intake(intakeReq()));

        assertSame(failure, error);
        verify(records).delete(77L, EmergencyCommandFields.EVENT_CATALOG);
    }

    @Test
    void closeCase_runsCloseCaseOperation() {
        EntityRespDTO event = new EntityRespDTO();
        event.setId(41L);
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(EmergencyCommandFields.EVENT_STATUS, EmergencyCommandFields.STATUS_AFTERMATH);
        custom.put(EmergencyCommandFields.CASE_STATUS, EmergencyCommandFields.CASE_OPEN);
        event.setCustomFields(custom);
        event.setBaseFields(Map.of("entityTypeCode", EmergencyCommandFields.EVENT_CATALOG, "name", "泄漏"));
        when(records.get(41L, EmergencyCommandFields.EVENT_CATALOG)).thenReturn(event);

        EmergencyCommandCloseReqVO req = new EmergencyCommandCloseReqVO();
        req.setEventId("41");
        service.closeCase(req);

        verify(records).assertVisible(EmergencyCommandFields.EVENT_CATALOG, 41L);
        verify(records).runOperation(eq(EmergencyCommandFields.EVENT_CATALOG), eq(41L), eq("close_case"), any());
        verify(records, never()).update(any(), anyString(), any(), any(), any());
    }

    private static EmergencyCommandIntakeReqVO intakeReq() {
        EmergencyCommandIntakeReqVO req = new EmergencyCommandIntakeReqVO();
        req.setName("试报");
        req.setLongitude(120.0);
        req.setLatitude(30.0);
        return req;
    }

    private static EntityModelDTO model(String code) {
        EntityModelDTO model = new EntityModelDTO();
        model.setId(1L);
        model.setCode(code);
        model.setName(code);
        return model;
    }
}
