package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.framework.security.PageAccess;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.PostAssignmentQueryService;
import cn.cheers.x.system.api.permission.RoleApi;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 业务操作授权：页面勾选 + 按操作授权。
 *
 * 管什么：判断当前登录人能不能发起某个业务操作（execute 与 available 共用）。
 * 规则：page_codes 非空且页面动作通过；若本角色在这本目录上还没有任何操作授权行，则页面权即可；
 * 一旦有行，就必须有这一条 operation_code 的授权。
 * 不管什么：条件、状态、字段必填（那些在 BusinessOperationService）。
 * 禁止：空 page_codes 当放行；把本类接到 executeInternal（可信入口跳过权限）。
 */
@Component
public class OperationAccess {

    public static final String DENY_NO_AUTH = "没有权限";
    public static final String DENY_NO_PAGE = "这个业务操作没有配置可以发起的页面";

    @Resource
    private PageAccess pageAccess;
    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private RoleApi roleApi;
    @Resource
    private PostAssignmentQueryService postAssignmentQueryService;

    /** 能发起返回空；不能发起返回原因。 */
    public String denyReason(BusinessOperationDefinition definition) {
        if (definition.pageCodes().isEmpty() || !StringUtils.hasText(definition.pageAction())) {
            return DENY_NO_PAGE;
        }
        if (!pageAccess.allowAny(definition.pageAction(), definition.pageCodes().toArray(String[]::new))) {
            return DENY_NO_AUTH;
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return DENY_NO_AUTH;
        }
        Set<Long> roleIds = roleIdsOf(userId);
        if (roleIds.isEmpty()) {
            return DENY_NO_AUTH;
        }
        if (!hasAnyGrantOnCatalog(roleIds, definition.entityTypeCode())) {
            return null;
        }
        if (!hasOperationGrant(roleIds, definition.entityTypeCode(), definition.operationCode())) {
            return DENY_NO_AUTH;
        }
        return null;
    }

    /** 不能发起就抛 403。 */
    public void require(BusinessOperationDefinition definition) {
        String reason = denyReason(definition);
        if (reason != null) {
            throw new ServiceException(403, reason);
        }
    }

    private boolean hasAnyGrantOnCatalog(Collection<Long> roleIds, String entityTypeCode) {
        Integer count = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(1) FROM dynamicbusiness.dynamic_operation_role_grant
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ?
                          AND role_id IN (%s)
                        """.formatted(placeholders(roleIds.size())),
                Integer.class,
                args(roleIds, entityTypeCode));
        return count != null && count > 0;
    }

    private boolean hasOperationGrant(Collection<Long> roleIds, String entityTypeCode, String operationCode) {
        Integer count = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(1) FROM dynamicbusiness.dynamic_operation_role_grant
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ?
                          AND operation_code = ? AND role_id IN (%s)
                        """.formatted(placeholders(roleIds.size())),
                Integer.class,
                args(roleIds, entityTypeCode, operationCode));
        return count != null && count > 0;
    }

    private Set<Long> roleIdsOf(Long userId) {
        Set<Long> roleIds = new LinkedHashSet<>();
        Collection<Long> direct = roleApi.getUserRoleIdListByUserId(userId).getCheckedData();
        if (direct != null) {
            roleIds.addAll(direct);
        }
        roleIds.addAll(postAssignmentQueryService.listActivePostRoleIds(userId));
        return roleIds;
    }

    private static String placeholders(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('?');
        }
        return sb.toString();
    }

    private static Object[] args(Collection<Long> roleIds, Object... prefix) {
        Object[] all = new Object[prefix.length + 1 + roleIds.size()];
        int i = 0;
        all[i++] = TenantContextHolder.getRequiredTenantId();
        for (Object p : prefix) {
            all[i++] = p;
        }
        for (Long roleId : roleIds) {
            all[i++] = roleId;
        }
        return all;
    }
}
