package cn.cheers.x.alarm.service;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.framework.test.core.ut.BaseDbUnitTest;
import cn.cheers.x.module.dynamicbusiness.api.alarm.AlarmCatalogWriteRpcApi;
import cn.cheers.x.alarm.config.AlarmTestConfiguration;
import cn.cheers.x.alarm.config.AlarmTestDataBuilder;
import cn.cheers.x.alarm.controller.admin.vo.alarm.*;
import cn.cheers.x.alarm.controller.admin.vo.type.AlarmTypeEntityVO;
import cn.cheers.x.alarm.dal.dataobject.AlarmDO;
import cn.cheers.x.alarm.dal.mysql.AlarmAttachmentMapper;
import cn.cheers.x.alarm.service.alarm.AlarmCatalogReader;
import cn.cheers.x.alarm.enums.*;
import cn.cheers.x.alarm.service.alarm.AlarmServiceImpl;
import cn.cheers.x.alarm.service.audit.AlarmAuditService;
import cn.cheers.x.alarm.service.notify.NotificationService;
import cn.cheers.x.alarm.service.type.AlarmTypeService;
import cn.cheers.x.alarm.service.websocket.AlarmWebSocketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import jakarta.annotation.Resource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AlarmService 单元测试
 * 
 * <p>测试告警触发、抑制、状态转换等核心逻辑</p>
 * 
 * <p>覆盖需求：FR-001（告警触发）、FR-009（告警抑制）</p>
 * <p>覆盖业务规则：BR-BIZ-001（5分钟抑制窗口）、BR-STA-001（状态流转）</p>
 *
 * @author 告警管理模块
 */
@Import({AlarmTestConfiguration.class, AlarmServiceImpl.class})
@DisplayName("AlarmService 单元测试")
public class AlarmServiceTest extends BaseDbUnitTest {

    @Resource
    private AlarmServiceImpl alarmService;

    @MockitoBean
    private AlarmCatalogReader alarmCatalogReader;

    @Resource
    private AlarmAttachmentMapper alarmAttachmentMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @MockitoBean
    private AlarmTypeService alarmTypeService;

    @MockitoBean
    private AlarmAuditService alarmAuditService;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private AlarmWebSocketService alarmWebSocketService;

    @MockitoBean
    private AlarmCatalogWriteRpcApi alarmCatalogWriteRpcApi;

    private static final Long CATALOG_ID = 88L;

    @BeforeEach
    void setUp() {
        // 配置 AlarmTypeService Mock
        when(alarmTypeService.existsAlarmType(anyLong())).thenReturn(true);
        
        AlarmTypeEntityVO typeEntity = new AlarmTypeEntityVO();
        typeEntity.setId(AlarmTestDataBuilder.DEFAULT_ALARM_TYPE_ID);
        typeEntity.setCategoryId(AlarmTestDataBuilder.DEFAULT_ALARM_CATEGORY_ID);
        typeEntity.setModelId(AlarmTestDataBuilder.DEFAULT_ALARM_MODEL_ID);
        when(alarmTypeService.getAlarmTypeEntity(anyLong())).thenReturn(typeEntity);
        when(alarmTypeService.getAlarmTypePath(anyLong())).thenReturn("环境告警 > 水位告警");
        
        // 配置 Redis Mock - 返回递增序号
        ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
        when(valueOps.increment(anyString())).thenReturn(1L);
        TenantContextHolder.setTenantId(1L);
        when(alarmCatalogWriteRpcApi.open(any())).thenReturn(CommonResult.success(88L));
        when(alarmCatalogWriteRpcApi.operate(any())).thenReturn(CommonResult.success(true));
        when(alarmCatalogWriteRpcApi.signalClose(any())).thenReturn(CommonResult.success(false));
    }

    // ========== 告警触发测试 ==========

    @Test
    @DisplayName("测试告警触发成功")
    void testTriggerAlarm_Success() {
        // 准备测试数据
        AlarmTriggerReqVO reqVO = AlarmTestDataBuilder.buildAlarmTriggerReqVO();
        
        // 执行
        AlarmRespVO result = alarmService.triggerAlarm(reqVO);
        
        // 验证
        assertNotNull(result);
        assertEquals(88L, result.getId());
        assertNotNull(result.getAlarmCode());
        assertEquals(AlarmStatusEnum.PENDING.getStatus(), result.getAlarmStatus());
        assertEquals(AlarmSourceEnum.SYSTEM.getSource(), result.getAlarmSource());
        assertEquals(reqVO.getAlarmLevel(), result.getAlarmLevel());
        assertEquals(reqVO.getDeviceId(), result.getDeviceId());
        verify(alarmCatalogWriteRpcApi).open(any());
        verify(alarmAuditService, never()).logAlarmCreate(any(AlarmDO.class), any());
        verify(alarmWebSocketService, never()).pushNewAlarm(any(AlarmDO.class));
    }

    @Test
    @DisplayName("触发不再查另一份告警，五分钟合并交给目录写入")
    void testTriggerAlarm_SuppressionDelegatedToCatalog() {
        AlarmTriggerReqVO reqVO = AlarmTestDataBuilder.buildAlarmTriggerReqVO();
        reqVO.setDeviceId(100L);
        reqVO.setAlarmTypeId(1L);

        AlarmRespVO result = alarmService.triggerAlarm(reqVO);

        assertEquals(88L, result.getId());
        verify(alarmCatalogWriteRpcApi).open(any());
        assertNull(alarmService.checkSuppression(100L, 1L));
    }

    @Test
    @DisplayName("旧告警类型表说不存在时，仍交给告警目录写入")
    void testTriggerAlarm_TypeNotExists() {
        when(alarmTypeService.existsAlarmType(999L)).thenReturn(false);
        AlarmTriggerReqVO reqVO = AlarmTestDataBuilder.buildAlarmTriggerReqVO();
        reqVO.setAlarmTypeId(999L);

        AlarmRespVO result = alarmService.triggerAlarm(reqVO);
        assertEquals(88L, result.getId());
        verify(alarmCatalogWriteRpcApi).open(any());
    }

    @Test
    @DisplayName("测试告警触发 - 无效告警级别")
    void testTriggerAlarm_InvalidLevel() {
        // 准备测试数据
        AlarmTriggerReqVO reqVO = AlarmTestDataBuilder.buildAlarmTriggerReqVO();
        reqVO.setAlarmLevel("INVALID_LEVEL");
        
        // 执行并验证异常
        assertThrows(Exception.class, () -> alarmService.triggerAlarm(reqVO));
    }

    // ========== 人工上报测试 ==========

    @Test
    @DisplayName("测试人工上报告警成功")
    void testReportAlarm_Success() {
        // 准备测试数据
        AlarmReportReqVO reqVO = AlarmTestDataBuilder.buildAlarmReportReqVO();
        
        // 执行
        AlarmRespVO result = alarmService.reportAlarm(reqVO);
        
        // 验证
        assertNotNull(result);
        assertNotNull(result.getId());
        assertEquals(AlarmStatusEnum.PENDING.getStatus(), result.getAlarmStatus());
        assertEquals(AlarmSourceEnum.MANUAL.getSource(), result.getAlarmSource());
    }

    // ========== 状态转换测试 ==========

    @Test
    @DisplayName("确认只提交目录上的标记处理中，不改本地记录")
    void testAcknowledgeAlarm_catalogOperation() {
        AlarmAcknowledgeReqVO reqVO = AlarmTestDataBuilder.buildAlarmAcknowledgeReqVO();

        alarmService.acknowledgeAlarm(CATALOG_ID, reqVO);

        verify(alarmCatalogWriteRpcApi).operate(any());
        verify(alarmAuditService, never()).logAlarmAcknowledge(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("信号消除只提交目录上的信号关闭")
    void testEliminateBySignal_catalogOperation() {
        when(alarmCatalogWriteRpcApi.signalClose(any())).thenReturn(CommonResult.success(true));
        assertTrue(alarmService.eliminateBySignal(11L, 22L));

        verify(alarmCatalogWriteRpcApi).signalClose(any());
    }

    @Test
    @DisplayName("处理只提交目录上的标记处理中，不改本地记录")
    void testHandleAlarm_catalogOperation() {
        AlarmHandleReqVO reqVO = AlarmTestDataBuilder.buildAlarmHandleReqVO();

        alarmService.handleAlarm(CATALOG_ID, reqVO);

        verify(alarmCatalogWriteRpcApi).operate(any());
    }

    @Test
    @DisplayName("关闭只提交目录上的关闭，不改本地记录")
    void testCloseAlarm_catalogOperation() {
        AlarmCloseReqVO reqVO = AlarmTestDataBuilder.buildAlarmCloseReqVO();

        alarmService.closeAlarm(CATALOG_ID, reqVO);

        verify(alarmCatalogWriteRpcApi).operate(any());
    }

    @Test
    @DisplayName("测试告警关闭失败 - 缺少关闭原因")
    void testCloseAlarm_NoReason() {
        // 准备关闭请求（无关闭原因）
        AlarmCloseReqVO reqVO = new AlarmCloseReqVO();
        reqVO.setCloseReason(null);
        
        // 执行并验证异常
        assertThrows(Exception.class, () -> alarmService.closeAlarm(CATALOG_ID, reqVO));
    }

    // ========== 告警编码生成测试 ==========

    @Test
    @DisplayName("测试告警编码生成")
    void testGenerateAlarmCode() {
        // 执行
        String code = alarmService.generateAlarmCode();
        
        // 验证格式：ALM-YYYYMMDD-XXXXX
        assertNotNull(code);
        assertTrue(code.startsWith("ALM-"));
        assertEquals(18, code.length()); // ALM-YYYYMMDD-XXXXX = 4+8+1+5 = 18 字符
    }

    // ========== 按编号读告警 ==========

    @Test
    @DisplayName("按编号读告警只读告警目录")
    void testGetAlarm_readsCatalog() {
        AlarmDO notice = new AlarmDO();
        notice.setId(CATALOG_ID);
        when(alarmCatalogReader.read(CATALOG_ID)).thenReturn(notice);

        assertSame(notice, alarmService.getAlarm(CATALOG_ID));
        verify(alarmCatalogReader).read(CATALOG_ID);
    }

    @Test
    @DisplayName("告警目录里没有这条时返回空")
    void testGetAlarm_missingInCatalog() {
        when(alarmCatalogReader.read(999L)).thenReturn(null);

        assertNull(alarmService.getAlarm(999L));
    }

    @Test
    @DisplayName("超时提醒只问告警目录，不改本地记录")
    void testCheckAndEscalateAlarms_catalogOnly() {
        when(alarmCatalogWriteRpcApi.remindOverdue(any())).thenReturn(CommonResult.success(List.of()));
        alarmService.checkAndEscalateAlarms();

        verify(alarmCatalogWriteRpcApi, times(4)).remindOverdue(any());
        verify(notificationService, never()).sendEscalationNotification(any(AlarmDO.class));
    }

}
