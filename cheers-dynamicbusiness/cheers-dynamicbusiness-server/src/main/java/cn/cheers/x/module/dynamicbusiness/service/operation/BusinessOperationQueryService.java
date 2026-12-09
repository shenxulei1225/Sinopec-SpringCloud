package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 业务操作的查询侧。
 *
 * 管什么：按目录读业务操作定义（含配置列表、按钮列表、共用形状上的操作）；读一条记录已经留下的业务操作记录。
 * 不管什么：执行业务操作、写记录、权限判断。
 * 禁止：读的时候补没发生的记录行；没有定义时编一个默认定义。
 */
@Service
public class BusinessOperationQueryService {

    private static final DateTimeFormatter LOG_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static BusinessOperationDefinition mapDefinition(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new BusinessOperationDefinition(
                rs.getString("entity_type_code"),
                rs.getString("operation_code"),
                rs.getString("operation_name"),
                rs.getString("state_field").trim(),
                OperationRuleRegistry.split(rs.getString("from_states")),
                rs.getString("to_state").trim(),
                BusinessOperationDefinition.parseEditableFields(rs.getString("editable_fields")),
                BusinessOperationDefinition.parseExtraInputs(rs.getString("extra_inputs")),
                rs.getString("criteria"),
                rs.getString("effects"),
                rs.getString("log_template"),
                OperationRuleRegistry.split(rs.getString("page_codes")),
                rs.getString("page_action").trim(),
                rs.getString("delete_mode").trim());
    }

    private static final RowMapper<BusinessOperationDefinition> DEFINITION_MAPPER =
            (rs, i) -> mapDefinition(rs);

    private static final RowMapper<BusinessOperationDefinitionRow> ROW_MAPPER = (rs, i) ->
            new BusinessOperationDefinitionRow(rs.getLong("id"), mapDefinition(rs), rs.getInt("sort_no"),
                    rs.getString("shared_shape_code"));

    private static final String SELECT_COLS = """
            SELECT id, entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
                   editable_fields::text AS editable_fields, extra_inputs::text AS extra_inputs,
                   criteria::text AS criteria, effects::text AS effects, log_template, page_codes, page_action,
                   shared_shape_code, sort_no, delete_mode
            FROM dynamicbusiness.dynamic_operation
            """;

    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private SharedShapeQueryService sharedShapeQueryService;

    /** 这本目录的这个业务操作。默认操作没有挂规则时返回空，调用方照常保存。 */
    public Optional<BusinessOperationDefinition> find(String entityTypeCode, String operationCode) {
        String catalog = entityTypeCode.trim();
        List<BusinessOperationDefinition> rows = jdbcTemplate.query(
                SELECT_COLS + """
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ? AND operation_code = ?
                        """,
                DEFINITION_MAPPER,
                tenantId(), catalog, operationCode);
        if (!rows.isEmpty()) {
            return Optional.of(rows.get(0));
        }
        for (String shapeCode : sharedShapeQueryService.listShapeCodesForCatalog(catalog)) {
            List<BusinessOperationDefinition> shapeRows = jdbcTemplate.query(
                    SELECT_COLS + """
                            WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ?
                              AND shared_shape_code = ? AND operation_code = ?
                            """,
                    DEFINITION_MAPPER,
                    tenantId(), shapeCode, shapeCode, operationCode);
            if (!shapeRows.isEmpty()) {
                return Optional.of(bindToCatalog(shapeRows.get(0), catalog));
            }
        }
        return Optional.empty();
    }

    /**
     * 配置页：这本目录业务操作表里的全部行（含 create/update/delete 可选行），按 sort_no。
     * 成员目录还会并入共用形状上的操作；同编码时本目录行优先。
     */
    public List<BusinessOperationDefinitionRow> listDefinitionRows(String entityTypeCode) {
        String catalog = entityTypeCode.trim();
        List<BusinessOperationDefinitionRow> catalogRows = jdbcTemplate.query(
                SELECT_COLS + """
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ?
                        ORDER BY sort_no, id
                        """,
                ROW_MAPPER,
                tenantId(), catalog);
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        List<BusinessOperationDefinitionRow> merged = new ArrayList<>();
        for (BusinessOperationDefinitionRow row : catalogRows) {
            seen.add(row.definition().operationCode());
            merged.add(row);
        }
        for (String shapeCode : sharedShapeQueryService.listShapeCodesForCatalog(catalog)) {
            List<BusinessOperationDefinitionRow> shapeRows = jdbcTemplate.query(
                    SELECT_COLS + """
                            WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ?
                              AND shared_shape_code = ?
                            ORDER BY sort_no, id
                            """,
                    ROW_MAPPER,
                    tenantId(), shapeCode, shapeCode);
            for (BusinessOperationDefinitionRow row : shapeRows) {
                if (seen.add(row.definition().operationCode())) {
                    merged.add(new BusinessOperationDefinitionRow(
                            row.id(), bindToCatalog(row.definition(), catalog), row.sortNo(), row.sharedShapeCode()));
                }
            }
        }
        return merged;
    }

    /** 形状上的定义绑回正在操作的目录，授权与写回都认目录编码。 */
    private static BusinessOperationDefinition bindToCatalog(BusinessOperationDefinition definition, String catalog) {
        if (definition.entityTypeCode().equals(catalog)) {
            return definition;
        }
        return new BusinessOperationDefinition(
                catalog,
                definition.operationCode(),
                definition.operationName(),
                definition.stateField(),
                definition.fromStates(),
                definition.toState(),
                definition.editableFields(),
                definition.extraInputs(),
                definition.criteria(),
                definition.effects(),
                definition.logTemplate(),
                definition.pageCodes(),
                definition.pageAction(),
                definition.deleteMode());
    }

    /** 配置页：按主键读一行。 */
    public Optional<BusinessOperationDefinitionRow> listDefinitionRowsById(Long id) {
        List<BusinessOperationDefinitionRow> rows = jdbcTemplate.query(
                SELECT_COLS + """
                        WHERE deleted = FALSE AND tenant_id = ? AND id = ?
                        """,
                ROW_MAPPER,
                tenantId(), id);
        return rows.stream().findFirst();
    }

    /**
     * 按钮目录：非默认操作（create/update/delete 不是按钮）。
     * 配置了可选行的默认操作也不出现在按钮列表里。
     * 没有配置页面的操作只给进程内调用，不出现在按钮上。
     */
    public List<BusinessOperationDefinition> listDefinitions(String entityTypeCode) {
        List<BusinessOperationDefinition> all = new ArrayList<>();
        for (BusinessOperationDefinitionRow row : listDefinitionRows(entityTypeCode)) {
            BusinessOperationDefinition definition = row.definition();
            if (BusinessOperationCodes.DEFAULTS.contains(definition.operationCode())) {
                continue;
            }
            if (definition.pageCodes() == null || definition.pageCodes().isEmpty()) {
                continue;
            }
            all.add(definition);
        }
        return all;
    }

    /** 这本目录里由业务操作推进的状态字段。默认「修改」不能改这些字段。 */
    public Set<String> managedStateFields(String entityTypeCode) {
        String catalog = entityTypeCode.trim();
        Set<String> fields = new LinkedHashSet<>(jdbcTemplate.queryForList(
                """
                        SELECT DISTINCT state_field FROM dynamicbusiness.dynamic_operation
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ? AND state_field <> ''
                        """,
                String.class, tenantId(), catalog));
        for (String shapeCode : sharedShapeQueryService.listShapeCodesForCatalog(catalog)) {
            fields.addAll(jdbcTemplate.queryForList(
                    """
                            SELECT DISTINCT state_field FROM dynamicbusiness.dynamic_operation
                            WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ?
                              AND shared_shape_code = ? AND state_field <> ''
                            """,
                    String.class, tenantId(), shapeCode, shapeCode));
        }
        return fields;
    }

    /** 已经发生的业务操作记录，按时间先后，每行「时间 句子」。没有行就是空表。 */
    public List<String> listLogLines(String entityTypeCode, Long entityId) {
        return jdbcTemplate.query(
                """
                        SELECT occurred_at, sentence FROM dynamicbusiness.dynamic_operation_log
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ? AND entity_id = ?
                        ORDER BY occurred_at, id
                        """,
                (rs, i) -> LOG_STAMP.format(rs.getTimestamp("occurred_at").toLocalDateTime())
                        + " " + rs.getString("sentence"),
                tenantId(), entityTypeCode, entityId);
    }

    private static Long tenantId() {
        return TenantContextHolder.getRequiredTenantId();
    }

    /**
     * 配置列表一行：表主键 + 运行时定义 + 排序。
     */
    public record BusinessOperationDefinitionRow(
            Long id,
            BusinessOperationDefinition definition,
            int sortNo,
            String sharedShapeCode
    ) {
    }
}
