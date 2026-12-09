package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.tenant.core.util.TenantUtils;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 作业许可到期扫描：有操作定义的租户才会扫；过期记录走 fail_expire。
 */
class WorkPermitExpireSchedulerTest {

    @Test
    void expireOverduePermits_runsFailExpireForDueRows() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        EntityTableNameHandler tables = mock(EntityTableNameHandler.class);
        BusinessOperationService ops = mock(BusinessOperationService.class);
        WorkPermitExpireScheduler scheduler = new WorkPermitExpireScheduler();
        ReflectionTestUtils.setField(scheduler, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(scheduler, "entityTableNameHandler", tables);
        ReflectionTestUtils.setField(scheduler, "businessOperationService", ops);

        when(jdbc.queryForList(anyString(), eq(Long.class), eq("work_permit"), eq("fail_expire")))
                .thenReturn(List.of(1L));
        when(tables.resolvePhysicalTableName("work_permit")).thenReturn("ent_work_permit_t1");
        when(jdbc.queryForList(anyString(), eq(Long.class), eq("已许可")))
                .thenReturn(List.of(42L));

        try (MockedStatic<TenantUtils> tenants = mockStatic(TenantUtils.class)) {
            tenants.when(() -> TenantUtils.execute(eq(1L), any(Runnable.class)))
                    .thenAnswer(invocation -> {
                        Runnable task = invocation.getArgument(1);
                        task.run();
                        return null;
                    });
            scheduler.expireOverduePermits();
        }

        verify(ops).executeInternal("work_permit", 42L, "fail_expire", Map.of());
    }

    @Test
    void expireOverduePermits_skipsWhenNoOperationTenants() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        EntityTableNameHandler tables = mock(EntityTableNameHandler.class);
        BusinessOperationService ops = mock(BusinessOperationService.class);
        WorkPermitExpireScheduler scheduler = new WorkPermitExpireScheduler();
        ReflectionTestUtils.setField(scheduler, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(scheduler, "entityTableNameHandler", tables);
        ReflectionTestUtils.setField(scheduler, "businessOperationService", ops);

        when(jdbc.queryForList(anyString(), eq(Long.class), eq("work_permit"), eq("fail_expire")))
                .thenReturn(List.of());

        scheduler.expireOverduePermits();

        verify(ops, never()).executeInternal(anyString(), anyLong(), anyString(), anyMap());
        verify(tables, never()).resolvePhysicalTableName(anyString());
    }
}
