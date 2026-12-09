package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 角色的业务操作授权：读写 dynamic_operation_role_grant。
 *
 * 管什么：按角色列出 / 整份替换勾选。
 * 不管什么：页面授权、运行时放行（见 OperationAccess）。
 * 禁止：在保存时 ensure 补业务操作定义。
 */
@Service
public class OperationRoleGrantService {

    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private BusinessOperationQueryService queryService;

    public List<GrantItem> listByRoleId(Long roleId) {
        if (roleId == null) {
            throw new ServiceException(400, "请选择角色");
        }
        return jdbcTemplate.query(
                """
                        SELECT entity_type_code, operation_code
                        FROM dynamicbusiness.dynamic_operation_role_grant
                        WHERE deleted = FALSE AND tenant_id = ? AND role_id = ?
                        ORDER BY entity_type_code, operation_code
                        """,
                (rs, i) -> new GrantItem(rs.getString("entity_type_code"), rs.getString("operation_code")),
                tenantId(), roleId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void replaceRoleGrants(Long roleId, List<GrantItem> items) {
        if (roleId == null) {
            throw new ServiceException(400, "请选择角色");
        }
        jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.dynamic_operation_role_grant
                        SET deleted = TRUE, update_time = CURRENT_TIMESTAMP
                        WHERE deleted = FALSE AND tenant_id = ? AND role_id = ?
                        """,
                tenantId(), roleId);
        if (items == null || items.isEmpty()) {
            return;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (GrantItem item : items) {
            if (item == null || !StringUtils.hasText(item.entityTypeCode()) || !StringUtils.hasText(item.operationCode())) {
                throw new ServiceException(400, "请选择目录和业务操作");
            }
            String type = item.entityTypeCode().trim();
            String code = item.operationCode().trim();
            String key = type + "\0" + code;
            if (!seen.add(key)) {
                continue;
            }
            if (queryService.find(type, code).isEmpty()) {
                throw new ServiceException(400, "这本目录没有业务操作：" + type + "/" + code);
            }
            jdbcTemplate.update(
                    """
                            INSERT INTO dynamicbusiness.dynamic_operation_role_grant (
                                role_id, entity_type_code, operation_code, tenant_id, creator, updater, deleted
                            ) VALUES (?, ?, ?, ?, '', '', FALSE)
                            """,
                    roleId, type, code, tenantId());
        }
    }

    private static Long tenantId() {
        return TenantContextHolder.getRequiredTenantId();
    }

    public record GrantItem(String entityTypeCode, String operationCode) {
    }
}
