package cn.cheers.x.module.dynamicbusiness.service.execution;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.category.CategoryDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.category.CategoryMapper;
import cn.cheers.x.module.dynamicbusiness.dataprocess.AlarmTypeCatalog;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmFieldCodes;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PatrolAnalysisAlarmRecorderTest {

    @Test
    void readsTheOnlyExecutionDevice() {
        Object binding = Map.of("ROBOT", Map.of("equipmentId", 900155));
        assertEquals(900155L, PatrolAnalysisAlarmRecorder.requireSingleExecutionEquipmentId(binding));
    }

    @Test
    void rejectsMissingOrMultipleExecutionDevices() {
        ServiceException missing = assertThrows(ServiceException.class,
                () -> PatrolAnalysisAlarmRecorder.requireSingleExecutionEquipmentId(Map.of()));
        assertTrue(missing.getMessage().contains("没有写下执行设备"));

        ServiceException multiple = assertThrows(ServiceException.class,
                () -> PatrolAnalysisAlarmRecorder.requireSingleExecutionEquipmentId(Map.of(
                        "ROBOT", Map.of("equipmentId", 1),
                        "UAV", Map.of("equipmentId", 2))));
        assertTrue(multiple.getMessage().contains("多台执行设备"));
    }

    @Test
    void onlyAlarmPayloadIsRecorded() {
        assertTrue(PatrolAnalysisAlarmRecorder.isAlarm(Map.of("analysisResult", "告警")));
        assertFalse(PatrolAnalysisAlarmRecorder.isAlarm(Map.of("analysisResult", "正常")));
    }

    @Test
    void alarmTitleStartsWithCapabilityName() {
        assertEquals("跑冒滴漏识别 · 法兰：有液体",
                PatrolAnalysisAlarmRecorder.alarmTitle("跑冒滴漏识别", "法兰", "有液体"));
    }

    @Test
    void missingCapabilityNameIsRejected() {
        ServiceException missing = assertThrows(ServiceException.class,
                () -> PatrolAnalysisAlarmRecorder.requireCapabilityName(Map.of("analysisResult", "告警")));
        assertTrue(missing.getMessage().contains("没有分析能力名称"));
    }

    @Test
    void analysisCategoryCodeIsStable() {
        assertEquals(AlarmTypeCatalog.ANALYSIS, PatrolAnalysisAlarmRecorder.analysisCategoryCode());
        assertEquals("智能分析", AlarmTypeCatalog.ANALYSIS_NAME);
    }

    @Test
    void requireAnalysisCategoryIdFailsLoudlyWhenMissing() {
        PatrolAnalysisAlarmRecorder recorder = new PatrolAnalysisAlarmRecorder();
        CategoryMapper categoryMapper = mock(CategoryMapper.class);
        when(categoryMapper.selectByCategoryTypeCode(AlarmFieldCodes.DIRECTORY)).thenReturn(List.of());
        try {
            var field = PatrolAnalysisAlarmRecorder.class.getDeclaredField("categoryMapper");
            field.setAccessible(true);
            field.set(recorder, categoryMapper);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
        ServiceException missing = assertThrows(ServiceException.class, recorder::requireAnalysisCategoryId);
        assertTrue(missing.getMessage().contains(AlarmTypeCatalog.ANALYSIS));
    }

    @Test
    void requireAnalysisCategoryIdReturnsSeededRow() {
        PatrolAnalysisAlarmRecorder recorder = new PatrolAnalysisAlarmRecorder();
        CategoryMapper categoryMapper = mock(CategoryMapper.class);
        CategoryDO row = new CategoryDO();
        row.setId(88L);
        row.setCode(AlarmTypeCatalog.ANALYSIS);
        when(categoryMapper.selectByCategoryTypeCode(AlarmFieldCodes.DIRECTORY)).thenReturn(List.of(row));
        try {
            var field = PatrolAnalysisAlarmRecorder.class.getDeclaredField("categoryMapper");
            field.setAccessible(true);
            field.set(recorder, categoryMapper);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
        assertEquals(88L, recorder.requireAnalysisCategoryId());
    }
}
