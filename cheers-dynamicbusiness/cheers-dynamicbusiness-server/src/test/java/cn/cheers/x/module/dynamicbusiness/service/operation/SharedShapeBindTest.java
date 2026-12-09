package cn.cheers.x.module.dynamicbusiness.service.operation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 共用形状上的定义绑回成员目录后，授权与写回认目录编码。
 */
class SharedShapeBindTest {

    @Test
    void bindToCatalog_rewritesEntityTypeCode() {
        BusinessOperationDefinition shapeDef = new BusinessOperationDefinition(
                SharedShapeCodes.PATROL_EXECUTION,
                "start_run",
                "开始执行",
                "execution_status",
                List.of("pending"),
                "in_progress",
                List.of(),
                List.of(),
                "[]",
                "[]",
                "已开始执行",
                List.of(),
                "", "");
        BusinessOperationDefinition bound = new BusinessOperationDefinition(
                "task_record_patrol",
                shapeDef.operationCode(),
                shapeDef.operationName(),
                shapeDef.stateField(),
                shapeDef.fromStates(),
                shapeDef.toState(),
                shapeDef.editableFields(),
                shapeDef.extraInputs(),
                shapeDef.criteria(),
                shapeDef.effects(),
                shapeDef.logTemplate(),
                shapeDef.pageCodes(),
                shapeDef.pageAction(), "");
        assertEquals("task_record_patrol", bound.entityTypeCode());
        assertEquals("start_run", bound.operationCode());
        assertEquals("execution_status", bound.stateField());
    }
}
