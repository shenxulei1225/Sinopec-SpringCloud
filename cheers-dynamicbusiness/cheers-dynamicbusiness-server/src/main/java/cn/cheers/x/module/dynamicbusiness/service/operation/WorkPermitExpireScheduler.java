package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.tenant.core.util.TenantUtils;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 作业许可到期自动标失效。
 *
 * <p>管什么：定时扫描「已许可」且有效期已过的作业许可，走 fail_expire 写成已失效。
 * <p>不管什么：批准、开工、关闭；页面按钮「标过期」；没有作业许可目录的租户。
 * <p>禁止：ensure 补目录、字段或操作定义；猜租户补数据；没有专用表时编假记录。
 */
@Component
@Slf4j
public class WorkPermitExpireScheduler {

    private static final String CATALOG = "work_permit";
    private static final String OPERATION = "fail_expire";
    private static final Pattern TABLE_NAME = Pattern.compile("^ent_[a-z0-9_]+$");

    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private EntityTableNameHandler entityTableNameHandler;
    @Resource
    private BusinessOperationService businessOperationService;

    @Scheduled(fixedDelayString = "${dynamicbusiness.work-permit.expire-delay-ms:60000}")
    public void expireOverduePermits() {
        List<Long> tenantIds = jdbcTemplate.queryForList(
                """
                        SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_operation
                        WHERE deleted = FALSE AND entity_type_code = ? AND operation_code = ?
                        """,
                Long.class, CATALOG, OPERATION);
        if (tenantIds.isEmpty()) {
            return;
        }
        for (Long tenantId : tenantIds) {
            if (tenantId == null || tenantId <= 0) {
                continue;
            }
            try {
                TenantUtils.execute(tenantId, this::expireCurrentTenant);
            } catch (RuntimeException failure) {
                log.error("作业许可过期扫描租户 {} 失败：{}", tenantId, failure.getMessage());
            }
        }
    }

    private void expireCurrentTenant() {
        String table = entityTableNameHandler.resolvePhysicalTableName(CATALOG);
        if (!StringUtils.hasText(table) || !TABLE_NAME.matcher(table).matches()) {
            return;
        }
        List<Long> ids = jdbcTemplate.queryForList(
                """
                        SELECT id FROM dynamicbusiness.%s
                        WHERE deleted = false
                          AND permit_status = ?
                          AND permit_valid_until IS NOT NULL
                          AND permit_valid_until < CURRENT_TIMESTAMP
                        ORDER BY id
                        LIMIT 200
                        """.formatted(table),
                Long.class, "已许可");
        for (Long id : ids) {
            if (id == null || id <= 0) {
                continue;
            }
            try {
                businessOperationService.executeInternal(CATALOG, id, OPERATION, Map.of());
            } catch (RuntimeException failure) {
                log.warn("作业许可 {} 自动过期失败：{}", id, failure.getMessage());
            }
        }
    }
}
