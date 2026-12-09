package cn.cheers.x.module.dynamicbusiness.service.operation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 打开版本管理时，把这本目录接上「版本发布」共用形状。
 *
 * <p>管什么：启用时写入形状和成员；关掉时卸下这本目录的成员。</p>
 * <p>不管什么：发布和撤回（版本命令调用业务操作）。</p>
 * <p>禁止：查询、打开发布或启动时发现没有成员再插入。</p>
 */
@Component
public class RecordPublishShapeMembership {

    private static final String SHAPE_NAME = "版本发布";
    private static final String FIELD = "publish_status";

    private final JdbcTemplate jdbcTemplate;

    public RecordPublishShapeMembership(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 这本目录开始用版本发布上的「发布」「撤回发布」。 */
    public void attach(Long tenantId, String entityTypeCode) {
        jdbcTemplate.update(
                """
                INSERT INTO dynamicbusiness.dynamic_shared_shape
                    (code, name, field_codes, creator, updater, tenant_id)
                SELECT ?, ?, ?, 'capability', 'capability', ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_shared_shape s
                    WHERE s.deleted = FALSE AND s.tenant_id = ? AND s.code = ?
                )
                """,
                SharedShapeCodes.RECORD_PUBLISH, SHAPE_NAME, FIELD, tenantId,
                tenantId, SharedShapeCodes.RECORD_PUBLISH);
        jdbcTemplate.update(
                """
                INSERT INTO dynamicbusiness.dynamic_shared_shape_member
                    (shape_code, entity_type_code, creator, updater, tenant_id)
                SELECT ?, ?, 'capability', 'capability', ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_shared_shape_member m
                    WHERE m.deleted = FALSE AND m.tenant_id = ?
                      AND m.shape_code = ? AND m.entity_type_code = ?
                )
                """,
                SharedShapeCodes.RECORD_PUBLISH, entityTypeCode, tenantId,
                tenantId, SharedShapeCodes.RECORD_PUBLISH, entityTypeCode);
        insertOperation(tenantId, "publish", "发布", "UNPUBLISHED", "PUBLISHED", "已发布", 1);
        insertOperation(tenantId, "unpublish", "撤回发布", "PUBLISHED", "UNPUBLISHED", "已撤回发布", 2);
    }

    /** 关掉版本管理后，这本目录不再使用版本发布上的操作。 */
    public void detach(Long tenantId, String entityTypeCode) {
        jdbcTemplate.update(
                """
                UPDATE dynamicbusiness.dynamic_shared_shape_member
                SET deleted = TRUE, updater = 'capability', update_time = CURRENT_TIMESTAMP
                WHERE deleted = FALSE AND tenant_id = ? AND shape_code = ? AND entity_type_code = ?
                """,
                tenantId, SharedShapeCodes.RECORD_PUBLISH, entityTypeCode);
    }

    private void insertOperation(Long tenantId, String code, String name, String fromState, String toState,
                                 String logTemplate, int sortNo) {
        jdbcTemplate.update(
                """
                INSERT INTO dynamicbusiness.dynamic_operation (
                    entity_type_code, shared_shape_code, operation_code, operation_name, state_field,
                    from_states, to_state, editable_fields, extra_inputs, criteria, effects,
                    log_template, page_codes, page_action, sort_no, creator, updater, tenant_id)
                SELECT ?, ?, ?, ?, 'publish_status', ?, ?,
                       '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb,
                       ?, '', '', ?, 'capability', 'capability', ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_operation own
                    WHERE own.deleted = FALSE AND own.tenant_id = ?
                      AND own.entity_type_code = ? AND own.operation_code = ?
                )
                """,
                SharedShapeCodes.RECORD_PUBLISH, SharedShapeCodes.RECORD_PUBLISH, code, name,
                fromState, toState, logTemplate, sortNo, tenantId,
                tenantId, SharedShapeCodes.RECORD_PUBLISH, code);
    }
}
