package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.module.dynamicbusiness.framework.security.PageAccess;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.PostAssignmentQueryService;
import cn.cheers.x.system.api.permission.RoleApi;
import cn.cheers.x.framework.common.pojo.CommonResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 页面权通过后，若角色在本目录有操作授权行，就必须有对应 operation_code。
 */
class OperationAccessTest {

    private PageAccess pageAccess;
    private JdbcTemplate jdbcTemplate;
    private RoleApi roleApi;
    private PostAssignmentQueryService postAssignmentQueryService;
    private OperationAccess access;

    @BeforeEach
    void setUp() {
        pageAccess = mock(PageAccess.class);
        jdbcTemplate = mock(JdbcTemplate.class);
        roleApi = mock(RoleApi.class);
        postAssignmentQueryService = mock(PostAssignmentQueryService.class);
        access = new OperationAccess();
        ReflectionTestUtils.setField(access, "pageAccess", pageAccess);
        ReflectionTestUtils.setField(access, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(access, "roleApi", roleApi);
        ReflectionTestUtils.setField(access, "postAssignmentQueryService", postAssignmentQueryService);
    }

    @Test
    void denyWhenNoPageConfigured() {
        BusinessOperationDefinition def = new BusinessOperationDefinition(
                "alarm", "close", "关闭", "alarm_handling_status",
                List.of("未处理"), "已处理", List.of(), List.of(),
                "[]", "[]", "", List.of(), "", "");
        assertEquals(OperationAccess.DENY_NO_PAGE, access.denyReason(def));
    }

    @Test
    void allowWhenPageOkAndNoGrantRows() {
        BusinessOperationDefinition def = new BusinessOperationDefinition(
                "alarm", "close", "关闭", "alarm_handling_status",
                List.of("未处理"), "已处理", List.of(), List.of(),
                "[]", "[]", "", List.of("alarm-center"), "maintain", "");
        when(pageAccess.allowAny(eq("maintain"), any(String[].class))).thenReturn(true);
        when(roleApi.getUserRoleIdListByUserId(7L)).thenReturn(CommonResult.success(List.of(11L)));
        when(postAssignmentQueryService.listActivePostRoleIds(7L)).thenReturn(Set.of());
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenReturn(0);

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class);
             MockedStatic<TenantContextHolder> tenant = mockStatic(TenantContextHolder.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(7L);
            tenant.when(TenantContextHolder::getRequiredTenantId).thenReturn(1L);
            assertNull(access.denyReason(def));
        }
    }

    @Test
    void denyWhenGrantRowsExistButOperationMissing() {
        BusinessOperationDefinition def = new BusinessOperationDefinition(
                "alarm", "close", "关闭", "alarm_handling_status",
                List.of("未处理"), "已处理", List.of(), List.of(),
                "[]", "[]", "", List.of("alarm-center"), "maintain", "");
        when(pageAccess.allowAny(eq("maintain"), any(String[].class))).thenReturn(true);
        when(roleApi.getUserRoleIdListByUserId(7L)).thenReturn(CommonResult.success(List.of(11L)));
        when(postAssignmentQueryService.listActivePostRoleIds(7L)).thenReturn(Set.of());
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), any(Object[].class)))
                .thenReturn(2)
                .thenReturn(0);

        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class);
             MockedStatic<TenantContextHolder> tenant = mockStatic(TenantContextHolder.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(7L);
            tenant.when(TenantContextHolder::getRequiredTenantId).thenReturn(1L);
            assertEquals(OperationAccess.DENY_NO_AUTH, access.denyReason(def));
        }
    }
}
