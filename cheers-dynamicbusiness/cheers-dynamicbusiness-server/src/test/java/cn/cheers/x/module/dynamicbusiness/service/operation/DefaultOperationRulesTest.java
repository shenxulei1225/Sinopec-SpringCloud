package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DefaultOperationRulesTest {

    private BusinessOperationQueryService queryService;
    private StoredRecordReader storedRecordReader;
    private DefaultOperationRules rules;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        queryService = mock(BusinessOperationQueryService.class);
        storedRecordReader = mock(StoredRecordReader.class);
        ObjectProvider<OperationCriterion> criteria = mock(ObjectProvider.class);
        when(criteria.iterator()).thenAnswer(i -> Stream.<OperationCriterion>of(new RejectBlankName()).iterator());
        ObjectProvider<OperationEffect> effects = mock(ObjectProvider.class);
        when(effects.iterator()).thenAnswer(i -> Stream.<OperationEffect>of(new StampRange()).iterator());
        OperationRuleRegistry registry = new OperationRuleRegistry(criteria, effects);
        registry.afterSingletonsInstantiated();
        rules = new DefaultOperationRules();
        ReflectionTestUtils.setField(rules, "queryService", queryService);
        ReflectionTestUtils.setField(rules, "ruleRegistry", registry);
        ReflectionTestUtils.setField(rules, "storedRecordReader", storedRecordReader);
        ReflectionTestUtils.setField(rules, "logWriter", mock(BusinessOperationLogWriter.class));
    }

    @Test
    void catalogWithoutConfig_savesAsIs() {
        when(queryService.managedStateFields("plain")).thenReturn(Set.of());
        when(queryService.find(any(), any())).thenReturn(Optional.empty());
        Map<String, Object> columns = new HashMap<>(Map.of("name", "a"));
        Map<String, Object> custom = new HashMap<>();

        rules.beforeCreate("plain", 1L, columns, custom, Set.of());
        rules.beforeUpdate("plain", 1L, 9L, false, columns, custom, Set.of());

        assertEquals(Map.of("name", "a"), columns);
        verifyNoInteractions(storedRecordReader);
    }

    @Test
    void createRules_checkThenMergeStagedFieldsIntoCustomWhenNotDedicated() {
        when(queryService.find("cert", "create")).thenReturn(Optional.of(definition("create")));

        assertThrows(ServiceException.class,
                () -> rules.beforeCreate("cert", 1L, new HashMap<>(), new HashMap<>(), Set.of()));

        Map<String, Object> columns = new HashMap<>(Map.of("name", "a"));
        Map<String, Object> custom = new HashMap<>();
        rules.beforeCreate("cert", 1L, columns, custom, Set.of());
        assertEquals("焊接", custom.get("range"));
    }

    @Test
    void createRules_routeStagedIntoPhysicalWhenDedicated() {
        when(queryService.find("cert", "create")).thenReturn(Optional.of(definition("create")));
        Map<String, Object> columns = new HashMap<>(Map.of("name", "a"));
        Map<String, Object> custom = new HashMap<>();
        rules.beforeCreate("cert", 1L, columns, custom, Set.of("range"));
        assertEquals("焊接", columns.get("range"));
    }

    @Test
    void defaultUpdate_cannotChangeStateManagedByOperations() {
        when(queryService.managedStateFields("repair")).thenReturn(Set.of("handle_status"));
        when(queryService.find("repair", "update")).thenReturn(Optional.empty());
        when(storedRecordReader.read("repair", 9L)).thenReturn(Map.of("handle_status", "need_info"));

        rules.beforeUpdate("repair", 1L, 9L, false, new HashMap<>(Map.of("handle_status", "need_info")),
                new HashMap<>(), Set.of());
        rules.beforeUpdate("repair", 1L, 9L, false, new HashMap<>(Map.of("fault_desc", "漏水")),
                new HashMap<>(), Set.of());
        assertThrows(ServiceException.class, () -> rules.beforeUpdate("repair", 1L, 9L, false,
                new HashMap<>(Map.of("handle_status", "submitted")), new HashMap<>(), Set.of()));
    }

    private static BusinessOperationDefinition definition(String code) {
        return new BusinessOperationDefinition("cert", code, "新建", "", List.of(), "",
                List.of(), List.of(),
                "[{\"rule\":\"reject_blank_name\"}]", "[{\"rule\":\"stamp_range\"}]", "", List.of(), "", "");
    }

    private static final class RejectBlankName implements OperationCriterion {
        @Override
        public String code() {
            return "reject_blank_name";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            if (context.merged().get("name") == null) {
                throw new ServiceException(400, "请填写名称");
            }
        }
    }

    private static final class StampRange implements OperationEffect {
        @Override
        public String code() {
            return "stamp_range";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            context.stage("range", "焊接");
        }
    }
}
