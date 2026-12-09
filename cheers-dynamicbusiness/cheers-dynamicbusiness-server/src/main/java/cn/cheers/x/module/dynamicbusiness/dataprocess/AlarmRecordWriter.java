package cn.cheers.x.module.dynamicbusiness.dataprocess;

import cn.cheers.x.framework.common.enums.UserTypeEnum;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.security.core.LoginUser;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.framework.tenant.core.util.TenantUtils;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogRemindItemDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityUpdateReqVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.category.CategoryDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.datapermission.CatalogOwnershipDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entitytype.EntityTypeDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.category.CategoryMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.entitytype.EntityTypeMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import cn.cheers.x.module.dynamicbusiness.framework.tenant.TenantPhysicalTableNames;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmLifecycleEventPublisher;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmModelCodes;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmRuleFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.CatalogOwnershipQueryService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityRpcFacadeService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.entity.relation.EntityCategoryRelationService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import cn.cheers.x.system.api.user.AdminUserApi;
import cn.cheers.x.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 把已经决定要记的告警写进告警目录。
 *
 * <p>管什么：按平台字段编码写入告警记录、抄规则帮助文、按分类编码挂类型、发生命周期事件；
 * 再次出现与信号关闭走 updateByOperation / executeInternal，与人工业务操作共用状态字段权威。</p>
 * <p>不管什么：创建目录/字段/型号；按中文名称找字段；比较读数；页面权限。</p>
 * <p>禁止：注入或调用 CatalogEnsure；缺型号或缺分类时静默补建；信号关闭绕过业务操作改状态；
 * 为了抑制再往旧告警表插一行。</p>
 */
@Service
@Slf4j
public class AlarmRecordWriter {

    /** 信号关闭专用业务操作；page_codes 为空，只允许 executeInternal。 */
    private static final String SIGNAL_CLOSE = "signal_close";
    /** 人在告警服务上点「确认 / 处理」时，目录上对应的已有操作。 */
    private static final String MARK_HANDLING = "mark_handling";
    /** 人在告警服务上点「关闭」时，目录上对应的已有操作。 */
    private static final String HUMAN_CLOSE = "close";
    /** 同一设备、同一告警分类，五分钟内不另开一条。 */
    private static final int SUPPRESSION_WINDOW_MINUTES = 5;
    /** 超时仍未处理时只追加脉络，不改处理状态。page_codes 为空，只允许 executeInternal。 */
    private static final String REMIND_OVERDUE = "remind_overdue";

    private static final String SUPER_USERNAME = "super";
    private static final ZoneId CLOCK = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter CLOCK_TEXT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final List<String> STORED_ALARM_FIELDS = List.of(
            AlarmFieldCodes.DEVICE,
            AlarmFieldCodes.LOCATION,
            AlarmFieldCodes.LEVEL,
            AlarmFieldCodes.CONTENT,
            AlarmFieldCodes.POINT,
            AlarmFieldCodes.TRIGGER_VALUE,
            AlarmFieldCodes.THRESHOLD,
            AlarmFieldCodes.HANDLING_STATUS,
            AlarmFieldCodes.HANDLING_TRACE,
            AlarmFieldCodes.REVIEW_STATUS,
            AlarmFieldCodes.CAUSE,
            AlarmFieldCodes.CONSEQUENCE,
            AlarmFieldCodes.LINKAGE_NOTE,
            AlarmFieldCodes.RESPONSE_TIME,
            AlarmFieldCodes.SHELVED_UNTIL);

    private static final List<String> RULE_HELP_FIELDS = List.of(
            AlarmFieldCodes.CAUSE,
            AlarmFieldCodes.CONSEQUENCE,
            AlarmFieldCodes.LINKAGE_NOTE,
            AlarmFieldCodes.RESPONSE_TIME);

    @Resource
    private EntityService entityService;
    @Resource
    private EntityRpcFacadeService entityRpcFacadeService;
    @Resource
    private EntityCategoryRelationService entityCategoryRelationService;
    @Resource
    private CategoryMapper categoryMapper;
    @Resource
    private CatalogOwnershipQueryService catalogOwnershipQueryService;
    @Resource
    private EntityTypeMapper entityTypeMapper;
    @Resource
    private ModelMapper modelMapper;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private AlarmLifecycleEventPublisher alarmLifecycleEventPublisher;
    @Resource
    private BusinessOperationService businessOperationService;
    @Resource
    private EntityTableNameHandler entityTableNameHandler;
    @Resource
    private JdbcTemplate jdbcTemplate;

    @Transactional(rollbackFor = Exception.class)
    public Long open(long tenantId, Long categoryId, String categoryCode, String recordCode,
                     String name, String level, String content, long deviceId, long locationId,
                     String triggerValue, String thresholdValue, String pointCode, Long ruleId) {
        if (deviceId <= 0) {
            throw new ServiceException(400, "告警缺少设备，不记");
        }
        Long[] written = new Long[1];
        inTenant(tenantId, () -> {
            EntityRespDTO device = requireDevice(deviceId);
            List<AlarmOwnershipCopy.Hop> hops = ownershipHops();
            List<NamedPlace> places = namedPlaces(
                    AlarmOwnershipCopy.fromDevice(device.getBaseFields(), device.getCustomFields(), hops),
                    "不记告警");
            Long typeId = resolveType(categoryId, categoryCode);
            EntityRespDTO existing = entityRpcFacadeService.getByCode(recordCode, AlarmFieldCodes.DIRECTORY);
            Map<String, Object> fields = fields(level, content, deviceId, locationText(places), triggerValue, thresholdValue, pointCode,
                    AlarmTypeCatalog.HANDLING_OPEN, ruleId);
            Long recordId;
            if (existing != null && existing.getId() != null) {
                fields.put(AlarmFieldCodes.HANDLING_TRACE,
                        appendTrace(text(existing.getCustomFields(), AlarmFieldCodes.HANDLING_TRACE), "再次出现。状态改为未处理。"));
                String previousReview = text(existing.getCustomFields(), AlarmFieldCodes.REVIEW_STATUS);
                fields.put(AlarmFieldCodes.REVIEW_STATUS, previousReview.isBlank()
                        ? AlarmTypeCatalog.REVIEW_PENDING
                        : previousReview);
                rewrite(existing.getId(), name, recordCode, fields, existing);
                recordId = existing.getId();
            } else {
                Long recentId = recentOpenId(deviceId, typeId);
                EntityRespDTO recent = recentId == null
                        ? null
                        : entityRpcFacadeService.get(recentId, AlarmFieldCodes.DIRECTORY);
                if (recent != null && recent.getId() != null) {
                    fields.put(AlarmFieldCodes.HANDLING_TRACE,
                            appendTrace(text(recent.getCustomFields(), AlarmFieldCodes.HANDLING_TRACE),
                                    "再次出现。状态改为未处理。"));
                    String previousReview = text(recent.getCustomFields(), AlarmFieldCodes.REVIEW_STATUS);
                    fields.put(AlarmFieldCodes.REVIEW_STATUS, previousReview.isBlank()
                            ? AlarmTypeCatalog.REVIEW_PENDING
                            : previousReview);
                    String keptCode = text(recent.getBaseFields(), "code");
                    rewrite(recent.getId(), name, keptCode.isBlank() ? recordCode : keptCode, fields, recent);
                    recordId = recent.getId();
                } else {
                    fields.put(AlarmFieldCodes.HANDLING_TRACE, traceLine(openedTrace(ruleId)));
                    fields.put(AlarmFieldCodes.REVIEW_STATUS, AlarmTypeCatalog.REVIEW_PENDING);
                    EntityCreateReqVO request = new EntityCreateReqVO();
                    request.setRegistryCode(AlarmFieldCodes.DIRECTORY);
                    Map<String, Object> baseFields = new LinkedHashMap<>();
                    baseFields.put("entityTypeCode", AlarmFieldCodes.DIRECTORY);
                    baseFields.put("modelId", alarmModelId());
                    baseFields.put("name", clip(name));
                    baseFields.put("code", recordCode);
                    baseFields.put("status", 1);
                    AlarmOwnershipCopy.writeRefs(baseFields, refsOf(places));
                    request.setBaseFields(baseFields);
                    request.setCustomFields(fields);
                    recordId = entityService.create(request);
                    entityCategoryRelationService.associate(recordId, typeId, AlarmFieldCodes.DIRECTORY);
                }
            }
            Long topicRuleId = alarmRuleId(ruleId);
            if (topicRuleId != null) {
                alarmLifecycleEventPublisher.publish(
                        tenantId, facilityColumn(places),
                        topicRuleId, recordId, deviceId,
                        AlarmTypeCatalog.PHASE_RAISED,
                        eventFacts(level, content, deviceId, places, triggerValue, thresholdValue, pointCode));
            }
            written[0] = recordId;
        });
        if (written[0] == null) {
            throw new ServiceException(500, "告警没有写入告警目录");
        }
        return written[0];
    }

    /**
     * 告警消除。经业务操作 signal_close 写成「已处理」（与人工路径统一），再按消除去对联动。
     * ruleId 是这次消除的告警规则。没有规则编号时只关记录，不对联动。
     */
    @Transactional(rollbackFor = Exception.class)
    public void close(long tenantId, String recordCode, Long ruleId) {
        inTenant(tenantId, () -> {
            EntityRespDTO existing = entityRpcFacadeService.getByCode(recordCode, AlarmFieldCodes.DIRECTORY);
            if (existing == null || existing.getId() == null) {
                throw new ServiceException(404, "没有找到要关闭的告警");
            }
            businessOperationService.executeInternal(
                    AlarmFieldCodes.DIRECTORY, existing.getId(), SIGNAL_CLOSE, Map.of());
            EntityRespDTO updated = entityRpcFacadeService.getByCode(recordCode, AlarmFieldCodes.DIRECTORY);
            Map<String, Object> fields = new LinkedHashMap<>();
            if (updated != null && updated.getCustomFields() != null) {
                fields.putAll(updated.getCustomFields());
            }
            fillStoredAlarmFields(updated == null ? existing : updated, fields);
            publishClear(tenantId, existing, fields, ruleId);
        });
    }

    private void publishClear(long tenantId, EntityRespDTO existing, Map<String, Object> fields, Long ruleId) {
        Long topicRuleId = alarmRuleId(ruleId);
        if (topicRuleId == null) {
            return;
        }
        List<NamedPlace> places = namedPlaces(
                AlarmOwnershipCopy.fromStored(existing.getBaseFields(), ownershipHops(), "告警消除没有填写"),
                "不能发布事件");
        Long equipmentId = FacilityOwningFieldCodes.extractId(fields.get(AlarmFieldCodes.DEVICE));
        if (equipmentId == null) {
            throw new ServiceException(400, "告警消除没有来源设备，不能发布事件");
        }
        alarmLifecycleEventPublisher.publish(
                tenantId, facilityColumn(places),
                topicRuleId, existing.getId(), equipmentId,
                AlarmTypeCatalog.PHASE_CLEARED, eventFactsFromStored(fields, places));
    }

    private static Long alarmRuleId(Long signalKey) {
        if (signalKey == null || signalKey == 0L) {
            return null;
        }
        return Math.abs(signalKey);
    }

    private void fillStoredAlarmFields(EntityRespDTO existing, Map<String, Object> fields) {
        if (existing.getBaseFields() == null) {
            return;
        }
        for (String code : STORED_ALARM_FIELDS) {
            if (fields.get(code) != null) {
                continue;
            }
            Object value = existing.getBaseFields().get(code);
            if (value != null) {
                fields.put(code, value);
            }
        }
    }

    private Map<String, Object> eventFactsFromStored(Map<String, Object> fields, List<NamedPlace> places) {
        Map<String, Object> event = new LinkedHashMap<>();
        Long deviceId = FacilityOwningFieldCodes.extractId(fields.get(AlarmFieldCodes.DEVICE));
        if (deviceId == null) {
            throw new ServiceException(400, "告警消除没有设备，不能发布事件");
        }
        event.put("device", namedRef(deviceId, "equipment", "告警事件没有设备名称，不发"));
        putPlaceFacts(event, places);
        copyFact(event, "level", fields, AlarmFieldCodes.LEVEL);
        copyFact(event, "content", fields, AlarmFieldCodes.CONTENT);
        copyFact(event, "pointCode", fields, AlarmFieldCodes.POINT);
        copyFact(event, "triggerValue", fields, AlarmFieldCodes.TRIGGER_VALUE);
        copyFact(event, "thresholdValue", fields, AlarmFieldCodes.THRESHOLD);
        return event;
    }

    public boolean shelved(long tenantId, String recordCode) {
        AtomicBoolean held = new AtomicBoolean(false);
        try {
            inTenant(tenantId, () -> held.set(shelfStillAhead(recordCode)));
        } catch (RuntimeException ex) {
            return false;
        }
        return held.get();
    }

    /**
     * 人在告警服务上确认、处理或关闭一条目录记录。
     * 只允许目录上已经有的 mark_handling、close。旧告警表里的行不从这里改。
     */
    @Transactional(rollbackFor = Exception.class)
    public void operate(long tenantId, long entityId, String operationCode, String note) {
        if (!MARK_HANDLING.equals(operationCode) && !HUMAN_CLOSE.equals(operationCode)) {
            throw new ServiceException(400, "这个告警操作不在目录上");
        }
        inTenant(tenantId, () -> {
            Map<String, Object> inputs = new LinkedHashMap<>();
            if (note != null && !note.isBlank()) {
                inputs.put("note", note.trim());
            }
            businessOperationService.executeInternal(
                    AlarmFieldCodes.DIRECTORY, entityId, operationCode, inputs);
        });
    }

    /**
     * 信号消除。先关点位规则那条稳定编号，再关脉络里写了同一信号键的目录记录。
     * 没有对应记录时返回 false，不新开、不改旧告警表。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean closeBySignal(long tenantId, long deviceId, long ruleId) {
        if (deviceId <= 0 || ruleId == 0L) {
            return false;
        }
        String stable = "alarm-open-" + deviceId + "-" + ruleId;
        boolean closed = false;
        if (stillOpen(tenantId, stable)) {
            close(tenantId, stable, ruleId);
            closed = true;
        }
        String coded = findOpenCodeBySignal(tenantId, deviceId, ruleId);
        if (coded != null && !coded.isBlank() && !coded.equals(stable)) {
            close(tenantId, coded, ruleId);
            closed = true;
        }
        return closed;
    }

    /**
     * 某一级别里，超过指定分钟仍是未处理、且还没写过超时提醒的目录记录。
     * 每条走业务操作 remind_overdue，处理状态保持未处理。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<AlarmCatalogRemindItemDTO> remindOverdue(long tenantId, String level, Integer olderThanMinutes) {
        if (level == null || level.isBlank() || olderThanMinutes == null || olderThanMinutes <= 0) {
            throw new ServiceException(400, "超时提醒要带级别和分钟数");
        }
        List<AlarmCatalogRemindItemDTO> reminded = new ArrayList<>();
        inTenant(tenantId, () -> {
            LocalDateTime deadline = LocalDateTime.now(CLOCK).minusMinutes(olderThanMinutes);
            for (AlarmCatalogRemindItemDTO item : queryOverdue(level.trim(), deadline)) {
                try {
                    businessOperationService.executeInternal(
                            AlarmFieldCodes.DIRECTORY, item.getId(), REMIND_OVERDUE, Map.of());
                    reminded.add(item);
                } catch (RuntimeException ex) {
                    log.warn("告警 {} 超时提醒没有写上：{}", item.getId(), ex.getMessage());
                }
            }
        });
        return reminded;
    }

    public boolean stillOpen(long tenantId, String recordCode) {
        AtomicBoolean open = new AtomicBoolean(false);
        try {
            inTenant(tenantId, () -> open.set(recordStillOpen(recordCode)));
        } catch (RuntimeException ex) {
            return false;
        }
        return open.get();
    }

    private boolean shelfStillAhead(String recordCode) {
        EntityRespDTO existing = entityRpcFacadeService.getByCode(recordCode, AlarmFieldCodes.DIRECTORY);
        if (existing == null) {
            return false;
        }
        String raw = text(existing.getCustomFields(), AlarmFieldCodes.SHELVED_UNTIL);
        LocalDateTime until = parseShelf(raw);
        return until != null && until.isAfter(LocalDateTime.now(CLOCK));
    }

    private boolean recordStillOpen(String recordCode) {
        EntityRespDTO existing = entityRpcFacadeService.getByCode(recordCode, AlarmFieldCodes.DIRECTORY);
        if (existing == null || existing.getId() == null) {
            return false;
        }
        String handling = text(existing.getCustomFields(), AlarmFieldCodes.HANDLING_STATUS);
        return !AlarmTypeCatalog.HANDLING_CLOSED.equals(handling) && !"已处理".equals(handling);
    }

    private static LocalDateTime parseShelf(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim();
        for (DateTimeFormatter formatter : List.of(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                DateTimeFormatter.ISO_LOCAL_DATE_TIME)) {
            try {
                return LocalDateTime.parse(text, formatter);
            } catch (DateTimeParseException ignored) {
                // 换下一种常见写法。
            }
        }
        return null;
    }

    private List<AlarmOwnershipCopy.Hop> ownershipHops() {
        List<AlarmOwnershipCopy.Hop> hops = new ArrayList<>();
        for (CatalogOwnershipDO row : catalogOwnershipQueryService.listByRegistryCode(AlarmFieldCodes.DIRECTORY)) {
            if (row == null || row.getFieldCode() == null || row.getFieldCode().isBlank()
                    || row.getTargetRegistryCode() == null || row.getTargetRegistryCode().isBlank()) {
                continue;
            }
            String target = row.getTargetRegistryCode().trim();
            EntityTypeDO catalog = entityTypeMapper.selectByCode(target);
            String label = catalog == null || catalog.getName() == null || catalog.getName().isBlank()
                    ? target
                    : catalog.getName().trim();
            hops.add(new AlarmOwnershipCopy.Hop(
                    row.getFieldCode().trim(), label, target, Boolean.TRUE.equals(row.getRequired())));
        }
        return List.copyOf(hops);
    }

    private EntityRespDTO requireDevice(long deviceId) {
        EntityRespDTO device = entityRpcFacadeService.get(deviceId, "equipment");
        if (device == null) {
            throw new ServiceException(400, "没有这台设备，不记告警");
        }
        return device;
    }

    private List<NamedPlace> namedPlaces(List<AlarmOwnershipCopy.Ref> refs, String failure) {
        List<NamedPlace> named = new ArrayList<>();
        for (AlarmOwnershipCopy.Ref ref : refs) {
            EntityRespDTO row = entityRpcFacadeService.get(ref.id(), ref.targetRegistryCode());
            String name = row == null ? "" : text(row.getBaseFields(), "name");
            if (name.isBlank()) {
                throw new ServiceException(400, "「" + ref.label() + "」没有名称，" + failure);
            }
            named.add(new NamedPlace(ref, name));
        }
        return List.copyOf(named);
    }

    private static String locationText(List<NamedPlace> places) {
        StringBuilder text = new StringBuilder();
        for (NamedPlace place : places) {
            if (!text.isEmpty()) {
                text.append('、');
            }
            text.append(place.name());
        }
        return text.toString();
    }

    private static long facilityColumn(List<NamedPlace> places) {
        for (NamedPlace place : places) {
            if ("facility_id".equals(place.ref().fieldCode())) {
                return place.ref().id();
            }
        }
        return 0L;
    }

    private static List<AlarmOwnershipCopy.Ref> refsOf(List<NamedPlace> places) {
        List<AlarmOwnershipCopy.Ref> refs = new ArrayList<>();
        for (NamedPlace place : places) {
            refs.add(place.ref());
        }
        return refs;
    }

    private Long resolveType(Long categoryId, String categoryCode) {
        if (categoryId != null && categoryId > 0) {
            CategoryDO category = categoryMapper.selectById(categoryId);
            if (category == null || !AlarmFieldCodes.DIRECTORY.equals(category.getCategoryTypeCode())) {
                throw new ServiceException(400, "告警类型不在告警目录里");
            }
            return category.getId();
        }
        if (categoryCode == null || categoryCode.isBlank()) {
            throw new ServiceException(400, "告警缺少类型，不记");
        }
        return categoryIdByCode(categoryCode.trim());
    }

    private Long categoryIdByCode(String code) {
        List<CategoryDO> rows = categoryMapper.selectByCategoryTypeCode(AlarmFieldCodes.DIRECTORY);
        if (rows != null) {
            for (CategoryDO row : rows) {
                if (row != null && code.equals(row.getCode()) && row.getId() != null) {
                    return row.getId();
                }
            }
        }
        throw new ServiceException(500, "告警目录没有类型「" + code + "」");
    }

    private Long alarmModelId() {
        ModelDO model = modelMapper.selectByCode(AlarmModelCodes.ALARM_RECORD);
        if (model == null || model.getId() == null) {
            throw new ServiceException(500, "告警目录还没有型号「" + AlarmModelCodes.ALARM_RECORD + "」");
        }
        return model.getId();
    }

    private Map<String, Object> eventFacts(
            String level, String content, long deviceId, List<NamedPlace> places,
            String triggerValue, String thresholdValue, String pointCode
    ) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("device", namedRef(deviceId, "equipment", "告警事件没有设备名称，不发"));
        putPlaceFacts(event, places);
        putFact(event, "level", level);
        putFact(event, "content", content);
        putFact(event, "pointCode", pointCode);
        putFact(event, "triggerValue", triggerValue);
        putFact(event, "thresholdValue", thresholdValue);
        return event;
    }

    static Map<String, Object> namedEntityRef(String entityTypeCode, long id, String name) {
        if (entityTypeCode == null || entityTypeCode.isBlank() || id <= 0
                || name == null || name.isBlank()) {
            throw new ServiceException(400, "告警事件引用缺少编号或名称，不发");
        }
        Map<String, Object> ref = new LinkedHashMap<>();
        ref.put("entityTypeCode", entityTypeCode);
        ref.put("id", id);
        ref.put("name", name.trim());
        return ref;
    }

    private Map<String, Object> namedRef(long id, String entityTypeCode, String missingMessage) {
        EntityRespDTO row = entityRpcFacadeService.get(id, entityTypeCode);
        if (row == null || row.getId() == null) {
            throw new ServiceException(400, missingMessage);
        }
        String name = text(row.getBaseFields(), "name");
        if (name == null || name.isBlank()) {
            throw new ServiceException(400, missingMessage);
        }
        return namedEntityRef(entityTypeCode, row.getId(), name);
    }

    private static void putFact(Map<String, Object> event, String key, String value) {
        if (value != null && !value.isBlank()) {
            event.put(key, value.trim());
        }
    }

    private static void copyFact(Map<String, Object> event, String key, Map<String, Object> fields, String fieldCode) {
        putFact(event, key, text(fields, fieldCode));
    }

    private Map<String, Object> fields(String level, String content, long deviceId, String locationText,
                                       String triggerValue, String thresholdValue, String pointCode, String handling,
                                       Long ruleId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put(AlarmFieldCodes.LEVEL, textOrEmpty(level));
        fields.put(AlarmFieldCodes.CONTENT, textOrEmpty(content));
        fields.put(AlarmFieldCodes.DEVICE, Long.toString(deviceId));
        fields.put(AlarmFieldCodes.LOCATION, locationText);
        fields.put(AlarmFieldCodes.TRIGGER_VALUE, textOrEmpty(triggerValue));
        fields.put(AlarmFieldCodes.THRESHOLD, textOrEmpty(thresholdValue));
        fields.put(AlarmFieldCodes.POINT, textOrEmpty(pointCode));
        fields.put(AlarmFieldCodes.HANDLING_STATUS, textOrEmpty(handling));
        copyRuleHelp(fields, ruleId);
        return fields;
    }

    private void copyRuleHelp(Map<String, Object> fields, Long ruleId) {
        EntityRespDTO rule = ruleId == null || ruleId <= 0
                ? null
                : entityRpcFacadeService.get(ruleId, AlarmRuleFieldCodes.DIRECTORY);
        Map<String, Object> source = rule == null ? null : rule.getCustomFields();
        for (String code : RULE_HELP_FIELDS) {
            fields.put(code, text(source, code));
        }
    }

    private void rewrite(Long id, String name, String recordCode, Map<String, Object> fields, EntityRespDTO existing) {
        EntityUpdateReqVO request = new EntityUpdateReqVO();
        request.setId(id);
        request.setRegistryCode(AlarmFieldCodes.DIRECTORY);
        Map<String, Object> baseFields = new LinkedHashMap<>();
        baseFields.put("entityTypeCode", AlarmFieldCodes.DIRECTORY);
        baseFields.put("modelId", alarmModelId());
        baseFields.put("name", clip(name));
        baseFields.put("code", recordCode);
        baseFields.put("status", 1);
        AlarmOwnershipCopy.writeRefs(baseFields, AlarmOwnershipCopy.fromStored(
                existing == null ? null : existing.getBaseFields(), ownershipHops(), "这条告警没有填写"));
        request.setBaseFields(baseFields);
        request.setCustomFields(fields);
        // 再次出现会改处理状态；业务操作接管后须走 updateByOperation，避免被默认「修改」拦住。
        entityService.updateByOperation(request);
    }

    private static void putPlaceFacts(Map<String, Object> event, List<NamedPlace> places) {
        if (places.isEmpty()) {
            return;
        }
        if (places.size() == 1) {
            NamedPlace place = places.get(0);
            event.put("location", namedEntityRef(place.ref().targetRegistryCode(), place.ref().id(), place.name()));
        } else {
            Map<String, Object> location = new LinkedHashMap<>();
            location.put("name", locationText(places));
            event.put("location", location);
        }
        List<Map<String, Object>> ownership = new ArrayList<>();
        for (NamedPlace place : places) {
            Map<String, Object> ref = namedEntityRef(place.ref().targetRegistryCode(), place.ref().id(), place.name());
            ref.put("fieldCode", place.ref().fieldCode());
            ownership.add(ref);
        }
        event.put("ownership", ownership);
    }

    private record NamedPlace(AlarmOwnershipCopy.Ref ref, String name) {
    }

    private void inTenant(long tenantId, Runnable work) {
        boolean installed = SecurityFrameworkUtils.getLoginUserId() == null;
        if (installed) {
            LoginUser loginUser = new LoginUser();
            loginUser.setId(superUserId());
            loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(loginUser, null, Collections.emptyList()));
        }
        try {
            TenantUtils.execute(tenantId, work);
        } finally {
            if (installed) {
                SecurityContextHolder.clearContext();
            }
        }
    }

    private long superUserId() {
        try {
            AdminUserRespDTO user = adminUserApi.getUser(1L).getCheckedData();
            if (user != null && user.getId() != null && SUPER_USERNAME.equals(user.getUsername())) {
                return user.getId();
            }
        } catch (RuntimeException ignored) {
            // 读不到时仍用编号 1，和启动准备一致。
        }
        return 1L;
    }

    private static String text(Map<String, Object> fields, String key) {
        if (fields == null || fields.get(key) == null) {
            return "";
        }
        return String.valueOf(fields.get(key));
    }

    private static String textOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String appendTrace(String previous, String what) {
        String line = traceLine(what);
        if (previous == null || previous.isBlank()) {
            return line;
        }
        return previous.stripTrailing() + "\n" + line;
    }

    private static String traceLine(String what) {
        return LocalDateTime.now(CLOCK).format(CLOCK_TEXT) + " " + what;
    }

    /** 新开一条时写上信号键，消除时才能按设备和规则找到这条，而不另造字段。 */
    private static String openedTrace(Long ruleId) {
        if (ruleId == null || ruleId == 0L) {
            return "产生。";
        }
        return "产生。信号键 " + ruleId + "。";
    }

    /**
     * 五分钟内、同一设备、同一告警分类、还没处理完的目录记录。
     * 没有就返回 null，调用方照常新建。不读旧告警表。
     */
    private Long recentOpenId(long deviceId, long categoryId) {
        String alarmTable = entityTableNameHandler.resolvePhysicalTableName(AlarmFieldCodes.DIRECTORY);
        String relationTable = TenantPhysicalTableNames.requirePhysical("dynamic_entity_category_relation");
        requireSafeTable(alarmTable);
        requireSafeTable(relationTable);
        LocalDateTime start = LocalDateTime.now(CLOCK).minusMinutes(SUPPRESSION_WINDOW_MINUTES);
        List<Long> ids = jdbcTemplate.query(
                "SELECT e.id FROM " + alarmTable + " e"
                        + " WHERE e.deleted = false"
                        + " AND e.custom_fields->>'alarm_device' = ?"
                        + " AND COALESCE(e.custom_fields->>'alarm_handling_status','') NOT IN ('已处理','已关闭')"
                        + " AND e.create_time >= ?"
                        + " AND EXISTS (SELECT 1 FROM " + relationTable + " r"
                        + " WHERE r.deleted = false AND r.entity_id = e.id"
                        + " AND r.category_id = ? AND r.entity_type_code = 'alarm')"
                        + " ORDER BY e.create_time DESC LIMIT 1",
                (rs, row) -> rs.getLong(1),
                Long.toString(deviceId),
                java.sql.Timestamp.valueOf(start),
                categoryId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private String findOpenCodeBySignal(long tenantId, long deviceId, long ruleId) {
        String[] found = new String[1];
        inTenant(tenantId, () -> {
            String alarmTable = entityTableNameHandler.resolvePhysicalTableName(AlarmFieldCodes.DIRECTORY);
            requireSafeTable(alarmTable);
            List<String> codes = jdbcTemplate.query(
                    "SELECT e.code FROM " + alarmTable + " e"
                            + " WHERE e.deleted = false"
                            + " AND e.custom_fields->>'alarm_device' = ?"
                            + " AND COALESCE(e.custom_fields->>'alarm_handling_status','') NOT IN ('已处理','已关闭')"
                            + " AND e.custom_fields->>'alarm_handling_trace' LIKE ?"
                            + " ORDER BY e.create_time DESC LIMIT 1",
                    (rs, row) -> rs.getString(1),
                    Long.toString(deviceId),
                    "%信号键 " + ruleId + "。%");
            if (!codes.isEmpty()) {
                found[0] = codes.get(0);
            }
        });
        return found[0];
    }

    private List<AlarmCatalogRemindItemDTO> queryOverdue(String level, LocalDateTime deadline) {
        String alarmTable = entityTableNameHandler.resolvePhysicalTableName(AlarmFieldCodes.DIRECTORY);
        requireSafeTable(alarmTable);
        return jdbcTemplate.query(
                "SELECT e.id, e.code, e.name, e.create_time,"
                        + " e.custom_fields->>'alarm_content',"
                        + " e.custom_fields->>'alarm_device',"
                        + " e.custom_fields->>'alarm_location'"
                        + " FROM " + alarmTable + " e"
                        + " WHERE e.deleted = false"
                        + " AND e.custom_fields->>'alarm_handling_status' = '未处理'"
                        + " AND e.custom_fields->>'alarm_level' = ?"
                        + " AND e.create_time <= ?"
                        + " AND COALESCE(e.custom_fields->>'alarm_handling_trace','') NOT LIKE '%超时提醒%'"
                        + " ORDER BY e.create_time",
                (rs, row) -> {
                    AlarmCatalogRemindItemDTO item = new AlarmCatalogRemindItemDTO();
                    item.setId(rs.getLong(1));
                    item.setCode(rs.getString(2));
                    item.setName(rs.getString(3));
                    java.sql.Timestamp created = rs.getTimestamp(4);
                    item.setCreateTime(created == null ? null : created.toLocalDateTime());
                    item.setContent(rs.getString(5));
                    item.setDevice(rs.getString(6));
                    item.setLocation(rs.getString(7));
                    item.setLevel(level);
                    return item;
                },
                level,
                java.sql.Timestamp.valueOf(deadline));
    }

    private static void requireSafeTable(String table) {
        if (table == null || !table.matches("[A-Za-z][A-Za-z0-9_]*")) {
            throw new ServiceException(500, "告警表名不可用");
        }
    }

    private static String clip(String name) {
        if (name == null || name.isBlank()) {
            return "告警";
        }
        String trimmed = name.trim();
        return trimmed.length() <= 100 ? trimmed : trimmed.substring(0, 100);
    }
}
