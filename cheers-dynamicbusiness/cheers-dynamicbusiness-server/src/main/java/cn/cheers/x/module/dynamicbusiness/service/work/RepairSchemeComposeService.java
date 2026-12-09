package cn.cheers.x.module.dynamicbusiness.service.work;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityUpdateReqVO;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 抢修方案选用标准作业，并按抄下的许可证类型准备许可草稿。
 *
 * 管什么：响应已经启动、预案标明需要现场抢修之后，按介质、吊装、进罐选中一条已发布流程，把作业抄进这一次草稿。
 * 选用时把标准作业当时的编号、名称和步骤抄进这份方案，并抄下当时的许可证类型。抢维时为每种类型建一张草稿，并写上点名的人。
 * 不管什么：不填写事故概况、风险、资源和安全措施。不改方案和许可的审批状态。不改标准作业库，也不改流程。
 * 禁止：打开页面、启动响应这一笔、或再次保存时建方案。对不上已发布流程，或引用的作业不在，就拒绝，不另编步骤。
 */
@Service
public class RepairSchemeComposeService {

    private static final String SCHEME = "repair_scheme";
    private static final String STANDARD_WORK = "standard_work";
    private static final String PERMIT = "work_permit";
    private static final String EVENT = "emergency";
    private static final String PLAN = "emergentcy_plan";
    private static final String PROCESS = "sop";
    private static final ObjectMapper JSON = new ObjectMapper();

    private final EntityService entityService;
    private final BusinessOperationService businessOperationService;
    private final PermitHolderCheck permitHolderCheck;
    private final EntityTableNameHandler tableNameHandler;
    private final JdbcTemplate jdbcTemplate;

    public RepairSchemeComposeService(EntityService entityService,
                                      BusinessOperationService businessOperationService,
                                      PermitHolderCheck permitHolderCheck,
                                      EntityTableNameHandler tableNameHandler,
                                      JdbcTemplate jdbcTemplate) {
        this.entityService = entityService;
        this.businessOperationService = businessOperationService;
        this.permitHolderCheck = permitHolderCheck;
        this.tableNameHandler = tableNameHandler;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 响应已经是「响应中」，并且预案标明需要现场抢修时，按介质、吊装、进罐选中一条已发布流程。
     * 这一次还没有草稿时新建草稿，再把流程上的作业按顺序抄上。概况、风险、资源和安全措施留空。
     * 抢维为 false 时不建许可草稿。没有对上的流程，或流程里的作业不在，拒绝，不另编步骤。
     *
     * @return 这一次方案的编号
     */
    @Transactional(rollbackFor = Exception.class)
    public long generate(long eventId, String medium, boolean lift, boolean confined, boolean rush,
                         Map<String, List<Map<String, Object>>> holdersByKind) {
        EntityRespVO event = requireEvent(eventId);
        if (!"响应中".equals(field(event, "event_status"))) {
            throw new ServiceException(400, "响应还没启动，不能生成抢修方案");
        }
        long planId = longId(field(event, "plan_id"));
        if (planId <= 0) {
            throw new ServiceException(400, "这起事件没有选定预案");
        }
        EntityRespVO plan = entityService.get(planId, PLAN);
        if (plan == null) {
            throw new ServiceException(400, "选定的预案不存在");
        }
        if (!"是".equals(field(plan, "needs_field_repair"))) {
            throw new ServiceException(400, "这份预案没有标明需要现场抢修");
        }
        String sceneMedium = text(medium);
        if (!confined && !"油".equals(sceneMedium) && !"气".equals(sceneMedium)) {
            throw new ServiceException(400, "请说明介质是油还是气");
        }
        List<Long> workIds = orderedWorkIds(findRepairProcess(sceneMedium, lift, confined));
        long schemeId = openSchemeId(event);
        compose(schemeId, workIds, rush, holdersByKind);
        return schemeId;
    }

    /**
     * 把选中的标准作业当时的编号、名称和步骤抄上方案。抢维为 true 时，按种类各准备一张许可草稿。
     * 方案已批准或已归档时拒绝，避免改掉已经批过的选用结果。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<String> compose(long schemeId, List<Long> standardWorkIds, boolean rush,
                                Map<String, List<Map<String, Object>>> holdersByKind) {
        EntityRespVO scheme = requireScheme(schemeId);
        String status = text(scheme.getBaseFields().get("scheme_status"));
        if ("已批准".equals(status) || "已归档".equals(status) || "待审批".equals(status)) {
            throw new ServiceException(400, "方案正在审批或已经批准，不能再改选用的标准作业");
        }
        if (standardWorkIds == null || standardWorkIds.isEmpty()) {
            throw new ServiceException(400, "请从作业库选择标准作业");
        }
        List<List<Long>> groups = new ArrayList<>();
        List<Map<String, Object>> copiedWorks = new ArrayList<>();
        for (Long workId : standardWorkIds) {
            EntityRespVO work = entityService.get(workId, STANDARD_WORK);
            if (work == null || work.getBaseFields() == null) {
                throw new ServiceException(400, "所选标准作业不存在");
            }
            groups.add(StandardWorkPermitPlan.parseIds(work.getBaseFields().get("permit_type_ids")));
            copiedWorks.add(copyWork(work));
        }
        List<Long> typeIds = StandardWorkPermitPlan.unionIds(groups);
        writeSelection(scheme, copiedWorks, typeIds);
        if (rush) {
            ensureDrafts(scheme, typeIds, holdersByKind == null ? Map.of() : holdersByKind);
        }
        return typeIds.stream().map(String::valueOf).toList();
    }

    /** 常规路径：只通过方案，不动许可。 */
    @Transactional(rollbackFor = Exception.class)
    public void approveScheme(long schemeId) {
        businessOperationService.executeInternal(SCHEME, schemeId, "approve", Map.of());
    }

    /** 抢维路径：一次通过方案，并带上当时的许可草稿。 */
    @Transactional(rollbackFor = Exception.class)
    public void approveRush(long schemeId) {
        businessOperationService.executeInternal(SCHEME, schemeId, "approve_rush", Map.of());
    }

    /**
     * 抄下这一条作业当时的编号、名称和步骤。
     * 方案上只留这份抄件。之后改标准作业库，不改已经选用的方案。
     */
    private Map<String, Object> copyWork(EntityRespVO work) {
        Map<String, Object> copied = new LinkedHashMap<>();
        copied.put("id", work.getId());
        copied.put("name", text(work.getBaseFields().get("name")));
        Object steps = work.getBaseFields().get("step_tree_json");
        copied.put("stepTree", steps == null ? List.of() : steps);
        return copied;
    }

    /** 选用的标准作业存抄下的编号、名称和步骤。许可证类型仍只存当时的类型编号。 */
    private void writeSelection(EntityRespVO scheme, List<Map<String, Object>> copiedWorks, List<Long> typeIds) {
        Map<String, Object> base = new LinkedHashMap<>(scheme.getBaseFields());
        base.put("standard_work_ids", copiedWorks);
        base.put("required_permit_type_ids", refs(typeIds));
        EntityUpdateReqVO update = new EntityUpdateReqVO();
        update.setId(scheme.getId());
        update.setRegistryCode(SCHEME);
        update.setBaseFields(base);
        update.setCustomFields(scheme.getCustomFields() == null ? Map.of() : scheme.getCustomFields());
        entityService.update(update);
    }

    private void ensureDrafts(EntityRespVO scheme, List<Long> typeIds,
                              Map<String, List<Map<String, Object>>> holdersByKind) {
        for (Long typeId : typeIds) {
            EntityRespVO type = requireType(typeId);
            String range = text(type.getBaseFields().get("required_certificate_range"));
            List<Map<String, Object>> holders = holdersByKind.get(String.valueOf(typeId));
            permitHolderCheck.requireQualified(range, holders);
            Long existing = findDraft(scheme.getId(), typeId);
            if (existing == null) {
                createDraft(scheme, type, holders);
            } else {
                replaceHolders(existing, holders);
            }
        }
    }

    private void createDraft(EntityRespVO scheme, EntityRespVO type, List<Map<String, Object>> holders) {
        Map<String, Object> base = new LinkedHashMap<>();
        base.put("entityTypeCode", PERMIT);
        base.put("modelId", permitModelId());
        base.put("name", text(type.getBaseFields().get("name")) + "作业许可");
        base.put("status", 1);
        base.put("scheme_id", scheme.getId());
        base.put("facility_id", scheme.getBaseFields().get("facility_id"));
        base.put("permit_type_id", Map.of("entityTypeCode", "permit_type", "id", type.getId()));
        base.put("permit_status", "草稿");
        base.put("permit_holders", holders);
        base.put("permit_process_check", "未确认");
        base.put("permit_environment_check", "未确认");
        base.put("permit_qualification_check", "未确认");
        base.put("permit_material_check", "未确认");
        base.put("permit_safety_check", "未确认");
        EntityCreateReqVO create = new EntityCreateReqVO();
        create.setRegistryCode(PERMIT);
        create.setBaseFields(base);
        create.setCustomFields(Map.of());
        entityService.create(create);
    }

    private void replaceHolders(long permitId, List<Map<String, Object>> holders) {
        EntityRespVO permit = entityService.get(permitId, PERMIT);
        Map<String, Object> base = new LinkedHashMap<>(permit.getBaseFields());
        base.put("permit_holders", holders);
        EntityUpdateReqVO update = new EntityUpdateReqVO();
        update.setId(permitId);
        update.setRegistryCode(PERMIT);
        update.setBaseFields(base);
        update.setCustomFields(permit.getCustomFields() == null ? Map.of() : permit.getCustomFields());
        entityService.update(update);
    }

    private Long findDraft(long schemeId, long typeId) {
        String table = tableNameHandler.resolvePhysicalTableName(PERMIT);
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM dynamicbusiness." + table
                        + " WHERE tenant_id = ? AND deleted = false AND scheme_id = ? AND permit_type_id = ?"
                        + " ORDER BY id LIMIT 1",
                (rs, row) -> rs.getLong("id"),
                TenantContextHolder.getRequiredTenantId(), schemeId, typeId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private EntityRespVO requireType(long typeId) {
        EntityRespVO type = entityService.get(typeId, "permit_type");
        if (type == null || type.getBaseFields() == null) {
            throw new ServiceException(400, "所选许可证类型不存在");
        }
        return type;
    }

    private static List<Map<String, Object>> refs(List<Long> typeIds) {
        List<Map<String, Object>> refs = new ArrayList<>();
        for (Long typeId : typeIds) {
            refs.add(Map.of("entityTypeCode", "permit_type", "id", typeId));
        }
        return refs;
    }

    private long permitModelId() {
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM dynamicbusiness.dynamic_model WHERE tenant_id = ? AND code = 'MODEL-work-permit'"
                        + " AND deleted = false ORDER BY id LIMIT 1",
                (rs, row) -> rs.getLong("id"),
                TenantContextHolder.getRequiredTenantId());
        if (ids.isEmpty()) {
            throw new ServiceException(400, "作业许可还没有标准型号");
        }
        return ids.get(0);
    }

    /** 已发布、种类为抢修、并且介质、吊装、进罐对得上的那一条。多条或没有都拒绝。 */
    private String findRepairProcess(String medium, boolean lift, boolean confined) {
        List<String> matched = processesMatching(medium, lift, confined);
        if (matched.size() != 1) {
            throw new ServiceException(400, matched.isEmpty()
                    ? "没有对得上的已发布抢修流程"
                    : "对上了不止一条抢修流程");
        }
        return matched.get(0);
    }

    private List<String> processesMatching(String medium, boolean lift, boolean confined) {
        String table = tableNameHandler.resolvePhysicalTableName(PROCESS);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT attrs::text AS attrs, step_tree_json::text AS steps FROM dynamicbusiness." + table
                        + " WHERE tenant_id = ? AND deleted = false AND publish_status = 'PUBLISHED'"
                        + " AND procedure_kind = 'repair'",
                TenantContextHolder.getRequiredTenantId());
        List<String> matched = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (sceneMatches(readTree(text(row.get("attrs"))), medium, lift, confined)) {
                matched.add(text(row.get("steps")));
            }
        }
        return matched;
    }

    private static boolean sceneMatches(JsonNode attrs, String medium, boolean lift, boolean confined) {
        if (attrs == null || attrs.isMissingNode() || attrs.isNull()) {
            return false;
        }
        boolean processConfined = attrs.path("confined").asBoolean(false);
        if (confined) {
            return processConfined;
        }
        return !processConfined
                && attrs.path("lift").asBoolean(false) == lift
                && medium.equals(attrs.path("medium").asText(""));
    }

    /** 按步骤顺序展开作业编号。引用的作业不在作业库时拒绝。 */
    private List<Long> orderedWorkIds(String stepTree) {
        JsonNode nodes = readTree(stepTree).path("nodes");
        if (!nodes.isArray() || nodes.isEmpty()) {
            throw new ServiceException(400, "这条抢修流程没有步骤");
        }
        List<JsonNode> ordered = new ArrayList<>();
        nodes.forEach(ordered::add);
        ordered.sort(Comparator.comparingInt(node -> node.path("order").asInt(0)));
        List<Long> ids = new ArrayList<>();
        for (JsonNode node : ordered) {
            if (!"standard_work".equals(node.path("hangTypeCode").asText(""))) {
                throw new ServiceException(400, "抢修流程的步骤只能引用标准作业");
            }
            String code = node.path("refCode").asText("");
            Long workId = findWorkId(code);
            if (workId == null) {
                String title = node.path("title").asText(code);
                throw new ServiceException(400, "流程里的作业已经不在作业库：" + title);
            }
            ids.add(workId);
        }
        return ids;
    }

    private Long findWorkId(String code) {
        if (!org.springframework.util.StringUtils.hasText(code)) {
            return null;
        }
        String table = tableNameHandler.resolvePhysicalTableName(STANDARD_WORK);
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM dynamicbusiness." + table
                        + " WHERE tenant_id = ? AND code = ? AND deleted = false ORDER BY id LIMIT 1",
                (rs, row) -> rs.getLong("id"),
                TenantContextHolder.getRequiredTenantId(), code);
        return ids.isEmpty() ? null : ids.get(0);
    }

    /**
     * 这一次响应还没有方案时新建草稿。已有草稿或已驳回则沿用。
     * 待审批或已批准时拒绝，避免再写一条。
     * 所属响应用这起应急事件的编号。当前响应记在事件上。
     */
    private long openSchemeId(EntityRespVO event) {
        String table = tableNameHandler.resolvePhysicalTableName(SCHEME);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, scheme_status FROM dynamicbusiness." + table
                        + " WHERE tenant_id = ? AND deleted = false AND response_id = ?"
                        + " AND scheme_status IN ('草稿','已驳回','待审批','已批准') ORDER BY id",
                TenantContextHolder.getRequiredTenantId(), event.getId());
        Long reusable = null;
        for (Map<String, Object> row : rows) {
            String status = text(row.get("scheme_status"));
            if ("待审批".equals(status) || "已批准".equals(status)) {
                throw new ServiceException(400, "这一次响应已经有抢修方案");
            }
            reusable = ((Number) row.get("id")).longValue();
        }
        if (reusable != null) {
            return reusable;
        }
        Map<String, Object> base = new LinkedHashMap<>();
        base.put("entityTypeCode", SCHEME);
        base.put("modelId", schemeModelId());
        String eventName = field(event, "name");
        base.put("name", (eventName.isEmpty() ? "抢修" : eventName) + "抢修方案");
        base.put("status", 1);
        base.put("scheme_status", "草稿");
        base.put("scheme_version", 1);
        base.put("response_id", event.getId());
        EntityCreateReqVO create = new EntityCreateReqVO();
        create.setRegistryCode(SCHEME);
        create.setBaseFields(base);
        create.setCustomFields(Map.of());
        return entityService.create(create);
    }

    private long schemeModelId() {
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM dynamicbusiness.dynamic_model WHERE tenant_id = ? AND code = 'MODEL-repair-scheme'"
                        + " AND deleted = false ORDER BY id LIMIT 1",
                (rs, row) -> rs.getLong("id"),
                TenantContextHolder.getRequiredTenantId());
        if (ids.isEmpty()) {
            throw new ServiceException(400, "抢修方案还没有标准型号");
        }
        return ids.get(0);
    }

    private EntityRespVO requireEvent(long eventId) {
        EntityRespVO event = entityService.get(eventId, EVENT);
        if (event == null) {
            throw new ServiceException(400, "应急事件不存在");
        }
        return event;
    }

    private static String field(EntityRespVO entity, String code) {
        String fromBase = text(entity.getBaseFields() == null ? null : entity.getBaseFields().get(code));
        if (!fromBase.isEmpty()) {
            return fromBase;
        }
        return text(entity.getCustomFields() == null ? null : entity.getCustomFields().get(code));
    }

    private static long longId(String raw) {
        if (raw.isEmpty()) {
            return 0;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static JsonNode readTree(String raw) {
        try {
            return JSON.readTree(raw == null || raw.isBlank() ? "{}" : raw);
        } catch (Exception ex) {
            throw new ServiceException(400, "抢修流程读不出来");
        }
    }

    private EntityRespVO requireScheme(long schemeId) {
        EntityRespVO scheme = entityService.get(schemeId, SCHEME);
        if (scheme == null || scheme.getBaseFields() == null) {
            throw new ServiceException(400, "抢修方案不存在");
        }
        return scheme;
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }
}
