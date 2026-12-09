package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HotWorkPermitFaceCriteriaTest {

    private JdbcTemplate jdbcTemplate;
    private EntityTableNameHandler tables;

    @BeforeEach
    void setUp() {
        TenantContextHolder.setTenantId(1L);
        jdbcTemplate = mock(JdbcTemplate.class);
        tables = mock(EntityTableNameHandler.class);
        when(tables.resolvePhysicalTableName("permit_type")).thenReturn("ent_permit_type_t1");
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void submitPassesWhenFaceFilled() {
        stubHotWork();
        HotWorkPermitFaceCriteria.FaceReady rule =
                new HotWorkPermitFaceCriteria.FaceReady(jdbcTemplate, tables);
        assertDoesNotThrow(() -> rule.check(context(Map.of(
                "permit_type_id", Map.of("entityTypeCode", "permit_type", "id", 1),
                "hot_work_location", "一号罐区",
                "hot_work_method", "电焊",
                "hot_work_matter", "焊缝修补",
                "hot_work_plan_start", "2026-05-01 08:00:00",
                "hot_work_plan_end", "2026-05-01 16:00:00",
                "hot_work_operator_id", Map.of("entityTypeCode", "external_worker", "id", 9),
                "hot_work_risks", List.of("火灾", "触电")
        )), params()));
    }

    @Test
    void submitRejectsMissingRisk() {
        stubHotWork();
        HotWorkPermitFaceCriteria.FaceReady rule =
                new HotWorkPermitFaceCriteria.FaceReady(jdbcTemplate, tables);
        ServiceException error = assertThrows(ServiceException.class, () -> rule.check(context(Map.of(
                "permit_type_id", 1,
                "hot_work_location", "一号罐区",
                "hot_work_method", "电焊",
                "hot_work_matter", "焊缝修补",
                "hot_work_plan_start", "2026-05-01 08:00:00",
                "hot_work_plan_end", "2026-05-01 16:00:00",
                "hot_work_operator_id", 9,
                "hot_work_risks", List.of()
        )), params()));
        assertTrueMessage(error, "风险");
    }

    @Test
    void startRejectsWhenNotCleared() {
        stubHotWork();
        HotWorkPermitFaceCriteria.SiteCleared rule =
                new HotWorkPermitFaceCriteria.SiteCleared(jdbcTemplate, tables);
        ServiceException error = assertThrows(ServiceException.class, () -> rule.check(context(Map.of(
                "permit_type_id", 1,
                "hot_work_site_ok", "不可动火"
        )), params()));
        assertTrueMessage(error, "可动火");
    }

    @Test
    void closeRejectsWhenCannotEvacuate() {
        stubHotWork();
        HotWorkPermitFaceCriteria.EvacuateOk rule =
                new HotWorkPermitFaceCriteria.EvacuateOk(jdbcTemplate, tables);
        ServiceException error = assertThrows(ServiceException.class, () -> rule.check(context(Map.of(
                "permit_type_id", 1,
                "hot_work_can_evacuate", "不可撤离"
        )), params()));
        assertTrueMessage(error, "可撤离");
    }

    @Test
    void nonHotWorkSkipsFaceRule() {
        when(jdbcTemplate.queryForList(anyString(), eq(1L), eq(2L)))
                .thenReturn(List.of(Map.of(
                        "name", "受限空间",
                        "code", "permit-type-confined",
                        "required_certificate_range", "受限空间")));
        HotWorkPermitFaceCriteria.FaceReady rule =
                new HotWorkPermitFaceCriteria.FaceReady(jdbcTemplate, tables);
        assertDoesNotThrow(() -> rule.check(context(Map.of("permit_type_id", 2)), params()));
    }

    private void stubHotWork() {
        when(jdbcTemplate.queryForList(anyString(), eq(1L), eq(1L)))
                .thenReturn(List.of(Map.of(
                        "name", "动火二级",
                        "code", "permit-type-hot-work",
                        "required_certificate_range", "动火")));
    }

    private static OperationContext context(Map<String, Object> current) {
        return new OperationContext("work_permit", "submit", 10L, 1L, false, Map.of(), current);
    }

    private static OperationRuleParams params() {
        return new OperationRuleParams(Map.of());
    }

    private static void assertTrueMessage(ServiceException error, String part) {
        if (error.getMessage() == null || !error.getMessage().contains(part)) {
            throw new AssertionError("期望提示含「" + part + "」，实际：" + error.getMessage());
        }
    }
}
