package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * 业务操作定义的命令侧：数据管理「业务操作」配置页的增删改。
 *
 * 管什么：写入 / 软删 dynamic_operation；校验状态字段与已登记的条件、效果编码。
 * 不管什么：执行业务操作、页面权限、按角色授权。
 * 禁止：写未登记的 rule 编码；用 ensure 给每本目录补默认三行。
 */
@Service
public class BusinessOperationDefinitionService {

    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private BusinessOperationQueryService queryService;
    @Resource
    private OperationRuleRegistry ruleRegistry;

    public Optional<BusinessOperationQueryService.BusinessOperationDefinitionRow> get(Long id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        return queryService.listDefinitionRowsById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(BusinessOperationDefinitionSaveCommand cmd) {
        validate(cmd, null);
        jdbcTemplate.update(
                """
                        INSERT INTO dynamicbusiness.dynamic_operation (
                            entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
                            editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action,
                            shared_shape_code, sort_no, delete_mode, creator, updater, deleted, tenant_id
                        ) VALUES (
                            ?, ?, ?, ?, ?, ?,
                            CAST(? AS jsonb), CAST(? AS jsonb), CAST(? AS jsonb), CAST(? AS jsonb), ?, ?, ?,
                            ?, ?, ?, '', '', FALSE, ?
                        )
                        """,
                cmd.entityTypeCode(), cmd.operationCode(), cmd.operationName(),
                nullToEmpty(cmd.stateField()), nullToEmpty(cmd.fromStates()), nullToEmpty(cmd.toState()),
                jsonOrEmptyArray(cmd.editableFieldsJson()), jsonOrEmptyArray(cmd.extraInputsJson()),
                jsonOrEmptyArray(cmd.criteriaJson()), jsonOrEmptyArray(cmd.effectsJson()),
                nullToEmpty(cmd.logTemplate()), nullToEmpty(cmd.pageCodes()), nullToEmpty(cmd.pageAction()),
                nullToEmpty(cmd.sharedShapeCode()),
                cmd.sortNo() == null ? 0 : cmd.sortNo(),
                nullToEmpty(cmd.deleteMode()),
                tenantId());
        return jdbcTemplate.queryForObject(
                """
                        SELECT id FROM dynamicbusiness.dynamic_operation
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ? AND operation_code = ?
                        """,
                Long.class, tenantId(), cmd.entityTypeCode(), cmd.operationCode());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, BusinessOperationDefinitionSaveCommand cmd) {
        BusinessOperationQueryService.BusinessOperationDefinitionRow existing = requireRow(id);
        validate(cmd, existing);
        if (!existing.definition().entityTypeCode().equals(cmd.entityTypeCode())
                || !existing.definition().operationCode().equals(cmd.operationCode())) {
            throw new ServiceException(400, "不能改目录编码或业务操作编码，请删掉再建");
        }
        int updated = jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.dynamic_operation SET
                            operation_name = ?, state_field = ?, from_states = ?, to_state = ?,
                            editable_fields = CAST(? AS jsonb), extra_inputs = CAST(? AS jsonb),
                            criteria = CAST(? AS jsonb), effects = CAST(? AS jsonb),
                            log_template = ?, page_codes = ?, page_action = ?, shared_shape_code = ?, sort_no = ?,
                            delete_mode = ?, update_time = CURRENT_TIMESTAMP
                        WHERE id = ? AND deleted = FALSE AND tenant_id = ?
                        """,
                cmd.operationName(), nullToEmpty(cmd.stateField()), nullToEmpty(cmd.fromStates()),
                nullToEmpty(cmd.toState()),
                jsonOrEmptyArray(cmd.editableFieldsJson()), jsonOrEmptyArray(cmd.extraInputsJson()),
                jsonOrEmptyArray(cmd.criteriaJson()), jsonOrEmptyArray(cmd.effectsJson()),
                nullToEmpty(cmd.logTemplate()), nullToEmpty(cmd.pageCodes()), nullToEmpty(cmd.pageAction()),
                nullToEmpty(cmd.sharedShapeCode()),
                cmd.sortNo() == null ? existing.sortNo() : cmd.sortNo(),
                nullToEmpty(cmd.deleteMode()),
                id, tenantId());
        if (updated == 0) {
            throw new ServiceException(404, "业务操作定义不存在");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void softDelete(Long id) {
        int updated = jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.dynamic_operation
                        SET deleted = TRUE, update_time = CURRENT_TIMESTAMP
                        WHERE id = ? AND deleted = FALSE AND tenant_id = ?
                        """,
                id, tenantId());
        if (updated == 0) {
            throw new ServiceException(404, "业务操作定义不存在");
        }
    }

    private void validate(BusinessOperationDefinitionSaveCommand cmd, BusinessOperationQueryService.BusinessOperationDefinitionRow existing) {
        if (cmd == null) {
            throw new ServiceException(400, "请填写业务操作");
        }
        String type = requireText(cmd.entityTypeCode(), "目录编码不能为空");
        String code = requireText(cmd.operationCode(), "业务操作编码不能为空");
        requireText(cmd.operationName(), "业务操作名称不能为空");
        if (existing == null) {
            queryService.find(type, code).ifPresent(row -> {
                throw new ServiceException(400, "这本目录已经有这个业务操作编码");
            });
        }
        String stateField = nullToEmpty(cmd.stateField());
        String fromStates = nullToEmpty(cmd.fromStates());
        String toState = nullToEmpty(cmd.toState());
        if (!stateField.isEmpty() && fromStates.isEmpty()) {
            throw new ServiceException(400, "配置了状态字段就要写可以从哪些状态发起");
        }
        if (stateField.isEmpty() && (!fromStates.isEmpty() || !toState.isEmpty())) {
            throw new ServiceException(400, "没有状态字段时不要填起止状态");
        }
        validateDeleteMode(code, nullToEmpty(cmd.deleteMode()));
        ruleRegistry.assertRegisteredRules(cmd.criteriaJson(), true);
        ruleRegistry.assertRegisteredRules(cmd.effectsJson(), false);
    }

    /** 删除方式只认空和物理删除两种，并且只能写在默认「删除」行上。 */
    private static void validateDeleteMode(String operationCode, String deleteMode) {
        if (deleteMode.isEmpty()) {
            return;
        }
        if (!BusinessOperationDefinition.DELETE_MODE_PHYSICAL.equals(deleteMode)) {
            throw new ServiceException(400, "删除方式只能留空或填 physical");
        }
        if (!BusinessOperationCodes.DELETE.equals(operationCode)) {
            throw new ServiceException(400, "只有默认「删除」能选删除方式");
        }
    }

    private BusinessOperationQueryService.BusinessOperationDefinitionRow requireRow(Long id) {
        return queryService.listDefinitionRowsById(id)
                .orElseThrow(() -> new ServiceException(404, "业务操作定义不存在"));
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new ServiceException(400, message);
        }
        return value.trim();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static String jsonOrEmptyArray(String json) {
        if (!StringUtils.hasText(json)) {
            return "[]";
        }
        return json.trim();
    }

    private static Long tenantId() {
        return TenantContextHolder.getRequiredTenantId();
    }

    /**
     * 配置页提交的一笔业务操作定义。
     */
    public record BusinessOperationDefinitionSaveCommand(
            String entityTypeCode,
            String operationCode,
            String operationName,
            String stateField,
            String fromStates,
            String toState,
            String editableFieldsJson,
            String extraInputsJson,
            String criteriaJson,
            String effectsJson,
            String logTemplate,
            String pageCodes,
            String pageAction,
            Integer sortNo,
            String sharedShapeCode,
            String deleteMode
    ) {
    }
}
