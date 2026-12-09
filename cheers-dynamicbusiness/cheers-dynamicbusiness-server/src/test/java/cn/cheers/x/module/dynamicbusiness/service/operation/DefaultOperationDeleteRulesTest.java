package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 默认删除：有配置行才核对；没有行就直接过。
 */
class DefaultOperationDeleteRulesTest {

    private BusinessOperationQueryService queryService;
    private OperationRuleRegistry ruleRegistry;
    private StoredRecordReader storedRecordReader;
    private BusinessOperationLogWriter logWriter;
    private DefaultOperationRules rules;

    @BeforeEach
    void setUp() {
        queryService = mock(BusinessOperationQueryService.class);
        ruleRegistry = mock(OperationRuleRegistry.class);
        storedRecordReader = mock(StoredRecordReader.class);
        logWriter = mock(BusinessOperationLogWriter.class);
        rules = new DefaultOperationRules();
        ReflectionTestUtils.setField(rules, "queryService", queryService);
        ReflectionTestUtils.setField(rules, "ruleRegistry", ruleRegistry);
        ReflectionTestUtils.setField(rules, "storedRecordReader", storedRecordReader);
        ReflectionTestUtils.setField(rules, "logWriter", logWriter);
    }

    @Test
    void beforeDelete_noRow_skips() {
        when(queryService.find("device", BusinessOperationCodes.DELETE)).thenReturn(Optional.empty());
        DefaultOperationRules.DeletePlan plan = assertDoesNotThrow(() -> rules.beforeDelete("device", 1L, 9L));
        assertFalse(plan.physical());
        assertTrue(plan.children().isEmpty());
        verify(ruleRegistry, never()).checkAll(any(), any());
    }

    @Test
    void beforeDelete_withCriteria_runsCheck() {
        BusinessOperationDefinition definition = new BusinessOperationDefinition(
                "device", "delete", "删除", "", List.of(), "",
                List.of(), List.of(), "[{\"rule\":\"required\",\"field\":\"name\"}]", "[]", "已删除", List.of(), "", "");
        when(queryService.find("device", BusinessOperationCodes.DELETE)).thenReturn(Optional.of(definition));
        when(storedRecordReader.read("device", 9L)).thenReturn(Map.of("name", "泵"));
        rules.beforeDelete("device", 1L, 9L);
        verify(ruleRegistry).checkAll(eq("[{\"rule\":\"required\",\"field\":\"name\"}]"), any());
        verify(ruleRegistry).applyAll(eq("[]"), any());
    }

    @Test
    void beforeDelete_criteriaFail_propagates() {
        BusinessOperationDefinition definition = new BusinessOperationDefinition(
                "device", "delete", "删除", "", List.of(), "",
                List.of(), List.of(), "[{\"rule\":\"required\",\"field\":\"name\"}]", "[]", "", List.of(), "", "");
        when(queryService.find("device", BusinessOperationCodes.DELETE)).thenReturn(Optional.of(definition));
        when(storedRecordReader.read("device", 9L)).thenReturn(Map.of());
        doThrow(new ServiceException(400, "请填写 name")).when(ruleRegistry).checkAll(any(), any());
        assertThrows(ServiceException.class, () -> rules.beforeDelete("device", 1L, 9L));
    }

    @Test
    void beforeDelete_physicalWithChildren_returnsPlan() {
        BusinessOperationDefinition definition = new BusinessOperationDefinition(
                "task_excution_record", "delete", "删除", "", List.of(), "",
                List.of(), List.of(), "[]", "[{\"rule\":\"delete_child_records\"}]", "", List.of(), "", "physical");
        when(queryService.find("task_excution_record", BusinessOperationCodes.DELETE)).thenReturn(Optional.of(definition));
        when(storedRecordReader.read("task_excution_record", 9L)).thenReturn(Map.of());
        doAnswer(inv -> {
            OperationContext context = inv.getArgument(1);
            context.stageChildDelete("task_execution_step", List.of(31L, 32L));
            return null;
        }).when(ruleRegistry).applyAll(any(), any());

        DefaultOperationRules.DeletePlan plan = rules.beforeDelete("task_excution_record", 1L, 9L);

        assertTrue(plan.physical());
        assertEquals(Map.of("task_execution_step", List.of(31L, 32L)), plan.children());
    }
}
