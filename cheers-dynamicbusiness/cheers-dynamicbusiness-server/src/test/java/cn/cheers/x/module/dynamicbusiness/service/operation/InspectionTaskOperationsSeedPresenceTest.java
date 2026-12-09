package cn.cheers.x.module.dynamicbusiness.service.operation;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 巡检任务业务操作种子文件必须在 classpath 迁移目录里。
 * 管什么：防止漏提交 V321。不管什么：本机库是否已 migrate。
 */
class InspectionTaskOperationsSeedPresenceTest {

    @Test
    void migrationSqlContainsRequiredOperationCodes() throws Exception {
        Path sql = Path.of(
                "src/main/resources/db/migration/dynamicbusiness/V321__inspection_task_operations.sql");
        assertTrue(Files.isRegularFile(sql), "缺少 V321__inspection_task_operations.sql");
        String text = Files.readString(sql);
        assertTrue(text.contains("'publish_generate'"));
        assertTrue(text.contains("'abort_disable'"));
        assertTrue(text.contains("'rollback_draft'"));
        assertTrue(text.contains("'cancel_pending'"));
        assertTrue(text.contains("'start_run'"));
        assertTrue(text.contains("'complete_run'"));
        assertTrue(text.contains("'mark_fault'"));
        assertTrue(text.contains("manage_status"));
        assertTrue(text.contains("execution_status"));
        assertTrue(text.contains("'task'"));
        assertTrue(text.contains("'task_record_patrol'"));
    }
}
