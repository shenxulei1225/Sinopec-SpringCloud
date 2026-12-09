package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.tenant.core.util.TenantUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 后台扫描有时限的上报。
 *
 * 管什么：按租户找出已经配置了上报时限操作的应急事件，交给提醒服务判定。页面没打开也要跑。
 * 不管什么：不直接改事件表。不在这里创建事件主题目录或主题行。
 * 禁止：没有这条操作的租户被补上一份操作。
 */
@Component
@Slf4j
public class EmergencyReportReminderScheduler {

    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private EmergencyReportReminderService reminders;

    @Scheduled(fixedDelayString = "${emergency.report-reminder.delay-ms:60000}")
    public void scan() {
        List<Long> tenantIds = jdbcTemplate.queryForList(
                """
                        SELECT DISTINCT tenant_id FROM dynamicbusiness.dynamic_operation
                        WHERE deleted = FALSE AND entity_type_code = ? AND operation_code = ?
                        """,
                Long.class,
                EmergencyCommandFields.EVENT_CATALOG,
                EmergencyReportClock.OP_ARM);
        for (Long tenantId : tenantIds) {
            if (tenantId == null || tenantId <= 0) {
                continue;
            }
            try {
                TenantUtils.execute(tenantId, reminders::syncOpenEvents);
            } catch (RuntimeException failure) {
                log.error("上报时限扫描租户 {} 失败：{}", tenantId, failure.getMessage());
            }
        }
    }
}
