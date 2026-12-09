package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 定义保存时拒绝未登记的 rule。
 */
class BusinessOperationDefinitionValidationTest {

    private JdbcTemplate jdbcTemplate;
    private BusinessOperationQueryService queryService;
    private OperationRuleRegistry ruleRegistry;
    private BusinessOperationDefinitionService service;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        queryService = mock(BusinessOperationQueryService.class);
        ruleRegistry = mock(OperationRuleRegistry.class);
        service = new BusinessOperationDefinitionService();
        ReflectionTestUtils.setField(service, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(service, "queryService", queryService);
        ReflectionTestUtils.setField(service, "ruleRegistry", ruleRegistry);
    }

    @Test
    void create_rejectsUnknownCriterion() {
        when(queryService.find("work_permit", "start")).thenReturn(Optional.empty());
        doThrow(new ServiceException(400, "未登记的条件：no_such_rule"))
                .when(ruleRegistry).assertRegisteredRules("[{\"rule\":\"no_such_rule\"}]", true);

        BusinessOperationDefinitionService.BusinessOperationDefinitionSaveCommand cmd =
                new BusinessOperationDefinitionService.BusinessOperationDefinitionSaveCommand(
                        "work_permit", "start", "开工", "permit_status", "草稿", "审批中",
                        "[]", "[]", "[{\"rule\":\"no_such_rule\"}]", "[]", "", "work-permit", "maintain", 1, "", "");

        ServiceException ex = assertThrows(ServiceException.class, () -> service.create(cmd));
        assertTrue(ex.getMessage().contains("未登记的条件"));
        verify(ruleRegistry).assertRegisteredRules("[{\"rule\":\"no_such_rule\"}]", true);
    }
}
