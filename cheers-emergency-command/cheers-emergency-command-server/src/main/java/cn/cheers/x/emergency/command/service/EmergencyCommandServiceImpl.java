package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssessReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandChangeLevelReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandCloseReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandCompleteStepReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandSetStepStatusReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandDetailRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandEventRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandFromAlertReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandIntakeReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandJudgementReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandLevelRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandLocateReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRenameReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandReviseIntakeReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOwnershipFieldRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOwningUnitRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandPlanLevelRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandPlanRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandReportAlarmRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStartRuleRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStartReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandSubmitReportReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandTimelineRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStageRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStepNodeRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStepRespVO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.OwnershipDeclarationDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityModelDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 应急指挥写入实现。步骤正文在预案上。这起事件只记选定的预案、当前级别和已经发生的事。
 *
 * 研判把预案编号写到事件上。启动读这个编号，不复制步骤。
 * 记录都在动态数据管理，经 DynamicRecordGateway 读写。状态与脉络改写走那边的业务操作，本类只做预案校验、指挥班子计算等域逻辑。
 * 接报、转入先建记录再提交操作；操作失败时撤回刚建的记录，不留半截事件。
 * 变级不清掉原级别的记录。关闭把事件阶段改为结案，由关闭操作写入。
 * 禁止按事件分类另找预案，也禁止在查询时补一份预案；禁止本类再直接写 event_status。
 * 禁止接报/转入时 ensure 插入型号或步骤结构；缺型号直接报错，请先开通应急业务。
 *
 * 事件的所属场站、所属管线段和中心点只在接报、转入、补位置时写。研判、启动、变级、结案不改它们，
 * 也不读右上角选的站。每次按编号取事件都先核对登录人看得到这起事件。
 */
@Service
public class EmergencyCommandServiceImpl implements EmergencyCommandService {

    private static final int MATCH_PAGE_SIZE = 20;

    private static final String OP_INTAKE = "intake";
    private static final String OP_FROM_ALERT = "from_alert";
    private static final String OP_START_RESPONSE = "start_response";
    private static final String OP_ENTER_AFTERMATH = "enter_aftermath";
    private static final String OP_ENTER_WARNING = "enter_warning";
    private static final String OP_CHANGE_LEVEL = "change_level";
    private static final String OP_CLOSE_CASE = "close_case";
    private static final String OP_START_STEP = "start_step";
    private static final String OP_COMPLETE_STEP = "complete_step";
    private static final String OP_SET_STEP_STATUS = "set_step_status";
    private static final String OP_SUBMIT_REPORT = "submit_report";

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private OwningUnitResolver owningUnitResolver;
    @Resource
    private StockInoutService stockInoutService;
    @Resource
    private EmergencyCommandOrgService emergencyCommandOrgService;
    @Resource
    private EmergencyReportReminderService reportReminders;
    @Resource
    private EmergencyEventAccess eventAccess;

    @Override
    public PageResult<EmergencyCommandEventRespVO> pageEvents(
            String eventStatus, String eventType, Integer pageNo, Integer pageSize) {
        List<EntityRespDTO> matched = eventAccess.listVisible(eventStatus, eventType);
        int page = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 20 : pageSize;
        int from = Math.min((page - 1) * size, matched.size());
        int to = Math.min(from + size, matched.size());
        List<EmergencyCommandEventRespVO> rows = new ArrayList<>();
        for (EntityRespDTO entity : matched.subList(from, to)) {
            rows.add(toEvent(entity));
        }
        return new PageResult<>(rows, (long) matched.size());
    }

    @Override
    public EmergencyCommandEventRespVO getEvent(String eventId) {
        return toEvent(requireEvent(eventId));
    }

    @Override
    public EmergencyOwningUnitRespVO owningUnit(Long pipelineSegmentId, Long facilityId) {
        return owningUnitResolver.resolve(pipelineSegmentId, facilityId);
    }

    /**
     * 接报弹窗的归属项。只读当前租户对应急事件目录的声明。
     * 这个租户没声明时返回空列表，页面不画场站，也不画管线。
     */
    @Override
    public List<EmergencyOwnershipFieldRespVO> listOwnershipFields() {
        List<EmergencyOwnershipFieldRespVO> fields = new ArrayList<>();
        for (OwnershipDeclarationDTO view : records.ownershipDeclarations(EmergencyCommandFields.EVENT_CATALOG)) {
            EmergencyOwnershipFieldRespVO field = new EmergencyOwnershipFieldRespVO();
            field.setFieldCode(view.getFieldCode());
            field.setLabel(view.getFieldName());
            field.setTargetRegistryCode(view.getTargetRegistryCode());
            field.setRequired(Boolean.TRUE.equals(view.getRequired()));
            fields.add(field);
        }
        return fields;
    }

    /**
     * 人工接报。不写告警编号。事件停在待研判，等人选定预案。
     * 中心点必填，是之后列周边资源的圆心。发生时间写入事件的发生时间列。
     * 照片只存已经上传的地址。归属只写这本目录已经声明的字段，没声明的不写入。
     */
    @Override
    public String intake(EmergencyCommandIntakeReqVO reqVO) {
        requireWritableModels();
        Map<String, Object> placement = new LinkedHashMap<>();
        applyDeclaredOwnership(placement, reqVO.getOwnership(), null);
        putCenter(placement, reqVO.getLongitude(), reqVO.getLatitude(), reqVO.getLocationText());
        Map<String, Object> custom = new LinkedHashMap<>();
        String now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        custom.put(EmergencyCommandFields.OCCURRED_AT, occurAt(reqVO.getOccurTime(), now));
        custom.put(EmergencyCommandFields.TRIGGER_TIME, now);
        if (StringUtils.hasText(reqVO.getIntakeNote())) {
            custom.put(EmergencyCommandFields.INTAKE_NOTE, intakeNote(reqVO.getIntakeNote()));
        }
        List<String> photos = photoUrls(reqVO.getPhotoUrls());
        if (!photos.isEmpty()) {
            custom.put(EmergencyCommandFields.INTAKE_PHOTOS, new JSONArray(photos));
        }
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("source", "manual");
        inputs.put("summary", reqVO.getName().trim());
        return String.valueOf(createEvent(reqVO.getName().trim(), custom, placement, OP_INTAKE, inputs));
    }

    /** 告警转入。告警上没有坐标，中心点留空，进入指挥前由人在补位置里点出来。 */
    @Override
    public String openFromAlert(EmergencyCommandFromAlertReqVO reqVO) {
        requireWritableModels();
        String alertId = reqVO.getAlertId().trim();
        List<EntityRespDTO> existing = match(
                EmergencyCommandFields.EVENT_CATALOG,
                Map.of(EmergencyCommandFields.ALERT_ID, alertId));
        if (existing.size() > 1) {
            throw new ServiceException(400, "同一告警对应了多起应急事件");
        }
        if (existing.size() == 1) {
            throw new ServiceException(400, "该告警已经转入应急事件");
        }
        Map<String, Object> placement = new LinkedHashMap<>();
        applyDeclaredOwnership(placement, reqVO.getOwnership(), loadAlert(reqVO.getAlertId()));
        Map<String, Object> custom = new LinkedHashMap<>();
        String now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        custom.put(EmergencyCommandFields.ALERT_ID, alertId);
        custom.put(EmergencyCommandFields.TRIGGER_TIME, now);
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("source", "alert");
        inputs.put("summary", reqVO.getName().trim());
        return String.valueOf(createEvent(reqVO.getName().trim(), custom, placement, OP_FROM_ALERT, inputs));
    }

    /** 补上或改正事件中心点。结案后不再改。所属场站、所属管线段不在这里改。 */
    @Override
    public void locate(EmergencyCommandLocateReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        assertOpen(event);
        Map<String, Object> center = new LinkedHashMap<>();
        putCenter(center, reqVO.getLongitude(), reqVO.getLatitude(), reqVO.getLocationText());
        save(event, EmergencyCommandFields.EVENT_CATALOG, null, Map.of(), center);
    }

    /**
     * 待研判时改正事故经过和照片。
     * 名称、位置、发生时间不在这里改。研判之后拒绝，避免把后来的说法写回接报。
     */
    @Override
    public void reviseIntake(EmergencyCommandReviseIntakeReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        assertOpen(event);
        if (!EmergencyCommandFields.STATUS_PENDING.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "只有待研判的事件可以改正接报内容");
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        String note = text(reqVO.getIntakeNote());
        if (StringUtils.hasText(note)) {
            custom.put(EmergencyCommandFields.INTAKE_NOTE, intakeNote(note));
        } else {
            custom.put(EmergencyCommandFields.INTAKE_NOTE, null);
        }
        List<String> photos = photoUrls(reqVO.getPhotoUrls());
        if (photos.isEmpty()) {
            custom.put(EmergencyCommandFields.INTAKE_PHOTOS, null);
        } else {
            custom.put(EmergencyCommandFields.INTAKE_PHOTOS, new JSONArray(photos));
        }
        save(event, EmergencyCommandFields.EVENT_CATALOG, custom);
    }

    /** 只改这一条事件的名称。已结案拒绝。不改预案，不追加脉络。 */
    @Override
    public void rename(EmergencyCommandRenameReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        assertOpen(event);
        String name = reqVO.getName().trim();
        if (!StringUtils.hasText(name)) {
            throw new ServiceException(400, "事件名称不能为空");
        }
        save(event, EmergencyCommandFields.EVENT_CATALOG, name, Map.of(), Map.of());
    }

    /**
     * 旧的研判接口不再改阶段。成立必须在确认里选阶段。不成立走关闭。
     */
    @Override
    public void assess(EmergencyCommandAssessReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        if (Boolean.TRUE.equals(reqVO.getReal())) {
            throw new ServiceException(400, "请选择要进入的阶段");
        }
        closeToStage(event);
    }

    /**
     * 图层上点确认，或在修改弹框里点确认。
     * 一次提交预案、等级和要进入的阶段。按阶段执行对应业务操作，状态只由该操作改。
     * 结案之后仍可再选阶段，由那条操作把阶段改回去。
     */
    @Override
    public void confirmJudgement(EmergencyCommandJudgementReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        String stage = text(reqVO.getStage());
        if ("closed".equals(stage)) {
            closeToStage(event);
            return;
        }
        if (!StringUtils.hasText(reqVO.getPlanId())) {
            throw new ServiceException(400, "请选择预案");
        }
        EntityRespDTO plan = requireEffectivePlan(reqVO.getPlanId());
        String planId = String.valueOf(plan.getId());
        if ("warning".equals(stage)) {
            Map<String, Object> inputs = new LinkedHashMap<>();
            inputs.put("planId", planId);
            runOp(event.getId(), OP_ENTER_WARNING, inputs);
            reportReminders.sync(event.getId());
            return;
        }
        if ("aftermath".equals(stage)) {
            Map<String, Object> inputs = new LinkedHashMap<>();
            inputs.put("planId", planId);
            runOp(event.getId(), OP_ENTER_AFTERMATH, inputs);
            return;
        }
        if (!"response".equals(stage)) {
            throw new ServiceException(400, "请选择要进入的阶段");
        }
        String level = chosenLevel(plan, text(reqVO.getResponseLevel()));
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (EmergencyCommandFields.STATUS_RESPONDING.equals(status)) {
            adjustResponding(event, planId, level);
            return;
        }
        enterResponse(event, plan, planId, level);
    }

    /** 不成立或结案。阶段改为结案，由关闭操作写入。 */
    private void closeToStage(EntityRespDTO event) {
        if (EmergencyCommandFields.STATUS_CLOSED.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "这起事件已经结案");
        }
        runOp(event.getId(), OP_CLOSE_CASE, Map.of());
    }

    /**
     * 进入应急响应。指挥班子和当前预案状态在这里算好，交给启动响应操作写入。
     * 已经在响应中的不走这里。
     */
    private void enterResponse(EntityRespDTO event, EntityRespDTO plan, String planId, String level) {
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("planId", planId);
        inputs.put("level", level);
        inputs.put("commandOrg", emergencyCommandOrgService.snapshot(plan, event));
        inputs.put("currentPlanState", EmergencyCommandRecords.currentState(planId, level));
        runOp(event.getId(), OP_START_RESPONSE, inputs);
        reportReminders.sync(event.getId());
    }

    /**
     * 已经在应急响应里，只改预案或等级。阶段保持响应中，走改变级别。
     * 预案编号由这条操作的效果写入。
     */
    private void adjustResponding(EntityRespDTO event, String planId, String level) {
        String currentPlan = text(field(event, EmergencyCommandFields.PLAN_ID));
        String currentLevel = text(field(event, EmergencyCommandFields.RESPONSE_LEVEL));
        if (planId.equals(currentPlan) && level.equals(currentLevel)) {
            return;
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(EmergencyCommandFields.CURRENT_PLAN_STATE, EmergencyCommandRecords.currentState(planId, level));
        save(event, EmergencyCommandFields.EVENT_CATALOG, custom);
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("response_level", level);
        inputs.put("planId", planId);
        String writtenLevel = StringUtils.hasText(level) ? level : EmergencyCommandFields.UNGRADED_RESPONSE;
        inputs.put("response_level", writtenLevel);
        inputs.put("fromLevel", currentLevel);
        inputs.put("toLevel", writtenLevel);
        inputs.put("level", writtenLevel);
        runOp(event.getId(), OP_CHANGE_LEVEL, inputs);
        reportReminders.sync(event.getId());
    }

    /** 预案分了等级就必须选一档，并且这一档要有步骤。没分等级则不写等级。 */
    private static String chosenLevel(EntityRespDTO plan, String requested) {
        String level = text(requested);
        if (EmergencyCommandSteps.hasResponseLevels(field(plan, EmergencyCommandFields.STEP_TREE))) {
            if (!StringUtils.hasText(level)) {
                throw new ServiceException(400, "进入应急响应要选择响应等级");
            }
            if (!EmergencyCommandSteps.levelHasSteps(
                    field(plan, EmergencyCommandFields.STEP_TREE),
                    field(plan, EmergencyCommandFields.WARNING_STEPS),
                    level)) {
                throw new ServiceException(400, "该级别没有步骤");
            }
            return level;
        }
        return "";
    }

    /**
     * 启动响应：读事件上已经选定的预案。预案分了档时再读等级。
     * 没分档的预案不要求等级，也不因为没有等级而拒绝启动。
     * 只追加一条启动记录。不把步骤复制出来。
     */
    @Override
    public String start(EmergencyCommandStartReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_PENDING.equals(status)
                && !EmergencyCommandFields.STATUS_WARNING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)
                && !EmergencyCommandFields.STATUS_CLOSED.equals(status)) {
            throw new ServiceException(400, "当前阶段不能进入应急响应");
        }
        String level = text(field(event, EmergencyCommandFields.RESPONSE_LEVEL));
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (!StringUtils.hasText(planId)) {
            throw new ServiceException(400, "研判时没有选定预案");
        }
        EntityRespDTO plan = requireEffectivePlan(planId);
        if (EmergencyCommandSteps.hasResponseLevels(field(plan, EmergencyCommandFields.STEP_TREE))) {
            if (!StringUtils.hasText(level)) {
                throw new ServiceException(400, "研判时没有选定响应等级");
            }
            if (!EmergencyCommandSteps.levelHasSteps(
                    field(plan, EmergencyCommandFields.STEP_TREE),
                    field(plan, EmergencyCommandFields.WARNING_STEPS),
                    level)) {
                throw new ServiceException(400, "该级别没有步骤");
            }
        } else {
            level = "";
        }
        // 指挥班子和当前预案状态在这里算好，作为本次输入交给「启动响应」；操作上的效果原样写进事件。
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("planId", planId);
        inputs.put("level", level);
        inputs.put("commandOrg", emergencyCommandOrgService.snapshot(plan, event));
        inputs.put("currentPlanState", EmergencyCommandRecords.currentState(planId, level));
        runOp(event.getId(), OP_START_RESPONSE, inputs);
        reportReminders.sync(event.getId());
        return String.valueOf(event.getId());
    }

    @Override
    public List<EmergencyCommandPlanRespVO> listPlans() {
        List<EmergencyCommandPlanRespVO> plans = new ArrayList<>();
        for (EntityRespDTO plan : effectivePlans()) {
            plans.add(toPlan(plan));
        }
        return plans;
    }

    @Override
    public EmergencyCommandDetailRespVO detail(String eventId) {
        EntityRespDTO event = requireEvent(eventId);
        EmergencyCommandDetailRespVO detail = new EmergencyCommandDetailRespVO();
        detail.setEvent(toEvent(event));
        detail.setSteps(List.of());
        detail.setLevels(List.of());
        detail.setTimeline(List.of());
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        detail.setPlanId(planId);
        detail.setResponseLevel(text(field(event, EmergencyCommandFields.RESPONSE_LEVEL)));
        Object timeline = field(event, EmergencyCommandFields.EVENT_TIMELINE);
        detail.setStartedAt(EmergencyCommandRecords.startedAt(timeline));
        EntityRespDTO plan = loadPlan(planId);
        Object planSteps = plan == null ? null : field(plan, EmergencyCommandFields.STEP_TREE);
        Object warningSteps = plan == null ? null : field(plan, EmergencyCommandFields.WARNING_STEPS);
        Object aftermathSteps = plan == null ? null : field(plan, EmergencyCommandFields.AFTERMATH_STEPS);
        Object onsiteSteps = plan == null ? null : field(plan, EmergencyCommandFields.ONSITE_STEPS);
        detail.setLevels(toLevels(EmergencyCommandSteps.present(
                planSteps, warningSteps, aftermathSteps, onsiteSteps, timeline)));
        detail.setTimeline(toTimeline(timeline, planSteps, warningSteps, aftermathSteps, onsiteSteps));
        detail.setStages(readStages(planSteps));
        String stepLevel = detail.getResponseLevel();
        if (!StringUtils.hasText(stepLevel)) {
            stepLevel = EmergencyCommandSteps.ungradedResponseKey(planSteps);
        }
        if (StringUtils.hasText(stepLevel)) {
            for (EmergencyCommandLevelRespVO level : detail.getLevels()) {
                if (stepLevel.equals(level.getLevel())) {
                    detail.setSteps(flattenCurrent(level));
                    break;
                }
            }
        }
        fillPlans(detail, plan);
        fillCommandOrg(detail, event, plan, stepLevel);
        detail.setResponseFlow(EmergencyCommandFlow.graph(
                plan == null ? null : field(plan, EmergencyCommandFields.RESPONSE_FLOW)));
        detail.setStockInoutNodeKeys(stockInoutService.hungNodeKeys(plan));
        detail.setMeetingNodeKeys(stockInoutService.hungNodeKeys(plan, "emergency_meeting"));
        detail.setFieldGroupNodeKeys(stockInoutService.hungNodeKeys(plan, "field_group"));
        detail.setStockInoutSlips(stockInoutService.slips(event));
        detail.setReportAlarms(toReportAlarms(reportReminders.present(event)));
        detail.setClockAt(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        return detail;
    }

    /**
     * 改变当前级别。原级别已经记下的完成和上报留在脉络里。
     * 之后再完成或上报原级别的步骤，仍按那个级别追加。
     */
    @Override
    public void changeLevel(EmergencyCommandChangeLevelReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        assertOpen(event);
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "只有响应中的事件可以改变级别");
        }
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (!StringUtils.hasText(planId)) {
            throw new ServiceException(400, "这起事件还没有选定预案");
        }
        String nextLevel = reqVO.getResponseLevel().trim();
        String currentLevel = text(field(event, EmergencyCommandFields.RESPONSE_LEVEL));
        if (nextLevel.equals(currentLevel)) {
            return;
        }
        EntityRespDTO plan = requireEffectivePlan(planId);
        if (!EmergencyCommandSteps.levelHasSteps(
                field(plan, EmergencyCommandFields.STEP_TREE),
                field(plan, EmergencyCommandFields.WARNING_STEPS),
                nextLevel)) {
            throw new ServiceException(400, "该级别没有步骤");
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(EmergencyCommandFields.CURRENT_PLAN_STATE, EmergencyCommandRecords.currentState(planId, nextLevel));
        save(event, EmergencyCommandFields.EVENT_CATALOG, custom);
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("response_level", nextLevel);
        inputs.put("planId", planId);
        inputs.put("fromLevel", currentLevel);
        inputs.put("toLevel", nextLevel);
        inputs.put("level", nextLevel);
        runOp(event.getId(), OP_CHANGE_LEVEL, inputs);
        reportReminders.sync(event.getId());
    }

    /**
     * 把事件阶段改为结案。由关闭操作写入。已经结案的不再改。
     */
    @Override
    public void closeCase(EmergencyCommandCloseReqVO reqVO) {
        closeToStage(requireEvent(reqVO.getEventId()));
    }

    @Override
    public void completeStep(EmergencyCommandCompleteStepReqVO reqVO) {
        appendStep(reqVO, EmergencyCommandRecords.KIND_STEP_COMPLETED, "这一步已经完成");
    }

    /**
     * 记下这一步开始。已经完成的步骤不再改。已经开始过的保持第一条开始记录。
     */
    @Override
    public void startStep(EmergencyCommandCompleteStepReqVO reqVO) {
        appendStep(reqVO, EmergencyCommandRecords.KIND_STEP_STARTED, "这一步已经完成");
    }

    /**
     * 改选这一步的状态。未完成、执行中、已完成都可以互改。
     * 写在事件脉络上，后一次选择覆盖前面的开始或完成。不改预案。
     */
    @Override
    public void setStepStatus(EmergencyCommandSetStepStatusReqVO reqVO) {
        String chosen = reqVO.getRunStatus() == null ? "" : reqVO.getRunStatus().trim();
        if (!EmergencyCommandFields.STEP_OPEN.equals(chosen)
                && !EmergencyCommandFields.STEP_RUNNING.equals(chosen)
                && !EmergencyCommandFields.STEP_DONE.equals(chosen)) {
            throw new ServiceException(400, "步骤状态不对");
        }
        ParsedStep step = requireStep(reqVO.getEventId(), reqVO.getLevel(), reqVO.getNodeKey());
        JSONArray timeline = EmergencyCommandRecords.read(field(step.event(), EmergencyCommandFields.EVENT_TIMELINE));
        if (chosen.equals(EmergencyCommandSteps.currentRunStatus(timeline, step.level(), step.nodeKey()))) {
            return;
        }
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("planId", step.planId());
        inputs.put("level", step.level());
        inputs.put("nodeKey", step.nodeKey());
        inputs.put("runStatus", chosen);
        runOp(step.event().getId(), OP_SET_STEP_STATUS, inputs);
        reportReminders.sync(step.event().getId());
    }

    @Override
    public void submitReport(EmergencyCommandSubmitReportReqVO reqVO) {
        ParsedStep step = requireStep(reqVO.getEventId(), reqVO.getLevel(), reqVO.getNodeKey());
        if (!StringUtils.hasText(step.reportFormId())) {
            throw new ServiceException(400, "这一步没有信息表");
        }
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("planId", step.planId());
        inputs.put("level", step.level());
        inputs.put("nodeKey", step.nodeKey());
        inputs.put("reportFormId", step.reportFormId());
        if (reqVO.getFormData() != null && !reqVO.getFormData().isEmpty()) {
            inputs.put("formData", reqVO.getFormData());
        }
        runOp(step.event().getId(), OP_SUBMIT_REPORT, inputs);
        reportReminders.sync(step.event().getId());
    }

    /**
     * 按级别和步骤编号追加开始或完成。原级别的记录保留。
     * 同一步的完成只保留第一条。
     */
    private void appendStep(EmergencyCommandCompleteStepReqVO reqVO, String kind, String doneMessage) {
        ParsedStep step = requireStep(reqVO.getEventId(), reqVO.getLevel(), reqVO.getNodeKey());
        JSONArray timeline = EmergencyCommandRecords.read(field(step.event(), EmergencyCommandFields.EVENT_TIMELINE));
        if (EmergencyCommandRecords.hasStepRecord(
                timeline, EmergencyCommandRecords.KIND_STEP_COMPLETED, step.level(), step.nodeKey())) {
            throw new ServiceException(400, doneMessage);
        }
        if (EmergencyCommandRecords.KIND_STEP_STARTED.equals(kind)
                && EmergencyCommandRecords.hasStepRecord(
                        timeline, EmergencyCommandRecords.KIND_STEP_STARTED, step.level(), step.nodeKey())) {
            return;
        }
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("planId", step.planId());
        inputs.put("level", step.level());
        inputs.put("nodeKey", step.nodeKey());
        String op = EmergencyCommandRecords.KIND_STEP_STARTED.equals(kind) ? OP_START_STEP : OP_COMPLETE_STEP;
        runOp(step.event().getId(), op, inputs);
        reportReminders.sync(step.event().getId());
    }

    /**
     * 步骤必须在事件已选定的预案上。
     * 预警步骤在预警、响应中、后期处置都能记。
     * 现场处置不分级别。预警、响应中、后期处置都能记。点现场处置不改变事件阶段。
     * 响应步骤在响应中、后期处置都能记。进入后期处置不取消这两段原来能记的步骤。
     * 后期处置步骤只有进入后期处置后才能记。结案后不能记。
     */
    private ParsedStep requireStep(String eventId, String levelRaw, String nodeKeyRaw) {
        EntityRespDTO event = requireEvent(eventId);
        assertOpen(event);
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        String level = levelRaw == null ? "" : levelRaw.trim();
        String nodeKey = nodeKeyRaw == null ? "" : nodeKeyRaw.trim();
        boolean warning = EmergencyCommandFields.LEVEL_WARNING.equals(level);
        boolean onsite = EmergencyCommandFields.LEVEL_ONSITE.equals(level);
        boolean aftermath = EmergencyCommandFields.LEVEL_AFTERMATH.equals(level);
        boolean inAftermath = EmergencyCommandFields.STATUS_AFTERMATH.equals(status);
        if (warning) {
            if (!EmergencyCommandFields.STATUS_WARNING.equals(status)
                    && !EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                    && !inAftermath) {
                throw new ServiceException(400, "只有预警、响应中或后期处置的事件可以记录预警步骤");
            }
        } else if (onsite) {
            if (!EmergencyCommandFields.STATUS_WARNING.equals(status)
                    && !EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                    && !inAftermath) {
                throw new ServiceException(400, "只有预警、响应中或后期处置的事件可以记录现场处置步骤");
            }
        } else if (aftermath) {
            if (!inAftermath) {
                throw new ServiceException(400, "只有后期处置中的事件可以记录后期处置步骤");
            }
        } else if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status) && !inAftermath) {
            throw new ServiceException(400, "只有响应中或后期处置的事件可以记录响应步骤");
        }
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (!StringUtils.hasText(planId)) {
            throw new ServiceException(400, "这起事件还没有选定预案");
        }
        EntityRespDTO plan = requireEffectivePlan(planId);
        Object planSteps = field(plan, EmergencyCommandFields.STEP_TREE);
        Object warningSteps = field(plan, EmergencyCommandFields.WARNING_STEPS);
        Object aftermathSteps = field(plan, EmergencyCommandFields.AFTERMATH_STEPS);
        Object onsiteSteps = field(plan, EmergencyCommandFields.ONSITE_STEPS);
        if (!EmergencyCommandSteps.hasStep(planSteps, warningSteps, aftermathSteps, onsiteSteps, level, nodeKey)) {
            throw new ServiceException(400, "步骤不存在");
        }
        return new ParsedStep(event, planId, level, nodeKey,
                EmergencyCommandSteps.reportFormId(
                        planSteps, warningSteps, aftermathSteps, onsiteSteps, level, nodeKey));
    }

    private List<EmergencyCommandLevelRespVO> toLevels(List<EmergencyCommandSteps.LevelNodes> source) {
        List<EmergencyCommandLevelRespVO> levels = new ArrayList<>();
        for (EmergencyCommandSteps.LevelNodes level : source) {
            EmergencyCommandLevelRespVO row = new EmergencyCommandLevelRespVO();
            row.setLevel(level.level());
            List<EmergencyCommandStepNodeRespVO> nodes = new ArrayList<>();
            for (EmergencyCommandSteps.StepNode node : level.nodes()) {
                nodes.add(toNode(node));
            }
            row.setNodes(nodes);
            levels.add(row);
        }
        return levels;
    }

    private static EmergencyCommandStepNodeRespVO toNode(EmergencyCommandSteps.StepNode node) {
        EmergencyCommandStepNodeRespVO item = new EmergencyCommandStepNodeRespVO();
        item.setNodeKey(node.nodeKey());
        item.setParentNodeKey(node.parentNodeKey());
        item.setDescription(node.description());
        item.setOrder(node.order());
        item.setRunStatus(node.runStatus());
        item.setCompletedAt(node.completedAt());
        item.setStartedAt(node.startedAt());
        item.setStageKey(node.stageKey());
        item.setReportFormId(node.reportFormId());
        item.setDetailDescription(node.detailDescription());
        return item;
    }

    private List<EmergencyCommandStepRespVO> flattenCurrent(EmergencyCommandLevelRespVO level) {
        List<EmergencyCommandStepRespVO> steps = new ArrayList<>();
        if (level.getNodes() == null) {
            return steps;
        }
        for (EmergencyCommandStepNodeRespVO node : level.getNodes()) {
            EmergencyCommandStepRespVO step = new EmergencyCommandStepRespVO();
            step.setNodeKey(node.getNodeKey());
            step.setDescription(node.getDescription());
            step.setRunStatus(node.getRunStatus());
            steps.add(step);
        }
        return steps;
    }

    private static List<EmergencyCommandReportAlarmRespVO> toReportAlarms(List<EmergencyReportClock.Alarm> alarms) {
        List<EmergencyCommandReportAlarmRespVO> rows = new ArrayList<>();
        if (alarms == null) {
            return rows;
        }
        for (EmergencyReportClock.Alarm alarm : alarms) {
            EmergencyCommandReportAlarmRespVO row = new EmergencyCommandReportAlarmRespVO();
            row.setLevel(alarm.level());
            row.setNodeKey(alarm.nodeKey());
            row.setMetricName(alarm.metricName());
            row.setLimitMinutes(alarm.limitMinutes() > 0 ? alarm.limitMinutes() : null);
            row.setAnchor(alarm.anchor());
            row.setStatus(alarm.status());
            row.setDeadline(alarm.deadline());
            row.setRemainingMinutes(alarm.remainingMinutes());
            rows.add(row);
        }
        return rows;
    }

    private List<EmergencyCommandTimelineRespVO> toTimeline(
            Object raw, Object planSteps, Object warningSteps, Object aftermathSteps, Object onsiteSteps) {
        List<EmergencyCommandTimelineRespVO> rows = new ArrayList<>();
        JSONArray timeline = EmergencyCommandRecords.read(raw);
        for (int i = 0; i < timeline.size(); i++) {
            JSONObject row = timeline.getJSONObject(i);
            if (row == null) {
                continue;
            }
            EmergencyCommandTimelineRespVO item = new EmergencyCommandTimelineRespVO();
            item.setRecordId(text(row.get("recordId")));
            item.setKind(text(row.get("kind")));
            item.setAt(text(row.get("at")));
            item.setLevel(text(row.get("level")));
            item.setNodeKey(text(row.get("nodeKey")));
            item.setFromLevel(text(row.get("fromLevel")));
            item.setToLevel(text(row.get("toLevel")));
            item.setReportFormId(text(row.get("reportFormId")));
            item.setRecipients(textList(row.get("recipients")));
            item.setPlanId(text(row.get("planId")));
            item.setSource(text(row.get("source")));
            item.setSummary(text(row.get("summary")));
            item.setComment(text(row.get("comment")));
            item.setGroupName(text(row.get("groupName")));
            item.setRole(text(row.get("role")));
            item.setRoster(text(row.get("roster")));
            item.setMeetingNo(text(row.get("meetingNo")));
            item.setSubject(text(row.get("subject")));
            item.setDeadline(text(row.get("deadline")));
            item.setIssuer(text(row.get("issuer")));
            item.setIssuedAt(text(row.get("issuedAt")));
            item.setTransmitter(text(row.get("transmitter")));
            item.setTransmittedAt(text(row.get("transmittedAt")));
            item.setOrderContent(text(row.get("orderContent")));
            item.setReceiveOrg(text(row.get("receiveOrg")));
            item.setReceiveUnit(text(row.get("receiveUnit")));
            item.setReceiver(text(row.get("receiver")));
            item.setReceivedAt(text(row.get("receivedAt")));
            item.setRemark(text(row.get("remark")));
            item.setFiller(text(row.get("filler")));
            item.setReviewer(text(row.get("reviewer")));
            item.setReviewedAt(text(row.get("reviewedAt")));
            item.setSignature(text(row.get("signature")));
            if (StringUtils.hasText(item.getLevel()) && StringUtils.hasText(item.getNodeKey())) {
                item.setDescription(EmergencyCommandSteps.stepDescription(
                        planSteps, warningSteps, aftermathSteps, onsiteSteps, item.getLevel(), item.getNodeKey()));
            }
            rows.add(item);
        }
        return rows;
    }

    private List<EmergencyCommandStageRespVO> readStages(Object planSteps) {
        List<EmergencyCommandStageRespVO> stages = new ArrayList<>();
        for (EmergencyCommandSteps.StageDef stage : EmergencyCommandSteps.listStages(planSteps)) {
            EmergencyCommandStageRespVO row = new EmergencyCommandStageRespVO();
            row.setStageKey(stage.stageKey());
            row.setName(stage.name());
            stages.add(row);
        }
        return stages;
    }

    private void fillPlans(EmergencyCommandDetailRespVO detail, EntityRespDTO selected) {
        List<EmergencyCommandPlanRespVO> plans = new ArrayList<>();
        for (EntityRespDTO plan : effectivePlans()) {
            plans.add(toPlan(plan));
        }
        if (selected != null && plans.stream().noneMatch(plan -> detail.getPlanId().equals(plan.getId()))) {
            plans.add(0, toPlan(selected));
        }
        if (selected != null) {
            detail.setPlanName(text(RecordFields.name(selected)));
        }
        detail.setPlans(plans);
    }

    private EntityRespDTO loadPlan(String planId) {
        if (!StringUtils.hasText(planId)) {
            return null;
        }
        return records.get(parseId(planId, "预案编号不正确"), EmergencyCommandFields.PLAN_CATALOG);
    }

    /** 按预案编号读取。事件分类不参与这次查找。未发布则拒绝。 */
    private EntityRespDTO requireEffectivePlan(String planId) {
        EntityRespDTO plan = loadPlan(planId);
        if (plan == null) {
            throw new ServiceException(404, "应急预案不存在");
        }
        if (!publishedPlan(plan)) {
            throw new ServiceException(400, "这份预案还没有发布");
        }
        return plan;
    }

    /** 这一版的发布状态是已发布。没写发布状态不算已发布。 */
    private boolean publishedPlan(EntityRespDTO plan) {
        return EmergencyCommandFields.PLAN_PUBLISHED.equalsIgnoreCase(
                text(field(plan, EmergencyCommandFields.PLAN_PUBLISH_STATUS)));
    }

    /**
     * 指挥下拉里的预案：发布状态是已发布的那些版本。
     * 读这一版上已经保存的发布状态。不走列表筛选。
     * 没发布的版本不放进下拉，也不补成已发布。
     */
    private List<EntityRespDTO> effectivePlans() {
        List<EntityRespDTO> plans = new ArrayList<>();
        int pageSize = 200;
        for (int pageNo = 1; pageNo <= 20; pageNo++) {
            PageResult<EntityRespDTO> page = records.pageByFields(
                    EmergencyCommandFields.PLAN_CATALOG, Map.of(), pageNo, pageSize);
            List<EntityRespDTO> list = page == null || page.getList() == null ? List.of() : page.getList();
            for (EntityRespDTO plan : list) {
                if (publishedPlan(plan)) {
                    plans.add(plan);
                }
            }
            long total = page == null || page.getTotal() == null ? list.size() : page.getTotal();
            if (list.isEmpty() || (long) pageNo * pageSize >= total) {
                break;
            }
        }
        return plans;
    }

    private EmergencyCommandPlanRespVO toPlan(EntityRespDTO plan) {
        EmergencyCommandPlanRespVO item = new EmergencyCommandPlanRespVO();
        item.setId(String.valueOf(plan.getId()));
        item.setName(text(RecordFields.name(plan)));
        item.setLevels(planLevels(field(plan, EmergencyCommandFields.STEP_TREE)));
        item.setStartRules(startRules(field(plan, EmergencyCommandFields.START_RULES)));
        item.setNeedsFieldRepair(text(field(plan, "needs_field_repair")));
        return item;
    }

    private static List<EmergencyCommandPlanLevelRespVO> planLevels(Object raw) {
        List<EmergencyCommandPlanLevelRespVO> levels = new ArrayList<>();
        JSONObject pack = asPack(raw);
        if (pack == null) {
            return levels;
        }
        JSONArray methods = pack.getJSONArray("methods");
        if (methods == null) {
            return levels;
        }
        for (int i = 0; i < methods.size(); i++) {
            JSONObject method = methods.getJSONObject(i);
            if (method == null || !StringUtils.hasText(text(method.get("methodKey")))) {
                continue;
            }
            if (EmergencyCommandSteps.isUngradedResponseBucket(
                    text(method.get("methodKey")), text(method.get("label")))) {
                continue;
            }
            EmergencyCommandPlanLevelRespVO level = new EmergencyCommandPlanLevelRespVO();
            level.setLevel(text(method.get("methodKey")));
            String label = text(method.get("label"));
            level.setLabel(label.isEmpty() ? level.getLevel() : label);
            levels.add(level);
        }
        return levels;
    }

    /**
     * 读预案上每一级的定义：等级名称、分级标准、启动机构、启动和报告要求。
     * 级别键与步骤页签一致。原文没写的级别不补一条，没写的项留空。
     */
    private static List<EmergencyCommandStartRuleRespVO> startRules(Object raw) {
        List<EmergencyCommandStartRuleRespVO> rules = new ArrayList<>();
        JSONArray rows = EmergencyCommandRecords.read(raw);
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null) {
                continue;
            }
            String level = levelKey(text(row.get("level")));
            if (!StringUtils.hasText(level)) {
                continue;
            }
            EmergencyCommandStartRuleRespVO rule = new EmergencyCommandStartRuleRespVO();
            rule.setLevel(level);
            rule.setName(text(row.get("name")));
            rule.setCriteria(criteria(row.getJSONArray("criteria")));
            rule.setStarterOrg(text(row.get("starter_org")));
            rule.setCondition(text(row.get("condition")));
            rules.add(rule);
        }
        return rules;
    }

    /** 分级标准一条一行。空行不算一条。 */
    private static List<String> criteria(JSONArray raw) {
        List<String> items = new ArrayList<>();
        for (int i = 0; raw != null && i < raw.size(); i++) {
            String item = text(raw.get(i));
            if (StringUtils.hasText(item)) {
                items.add(item);
            }
        }
        return items;
    }

    /** 预案级别和步骤页签用同一套 I、II、III、IV。 */
    private static String levelKey(String raw) {
        return switch (raw) {
            case "Ⅰ", "I" -> "I";
            case "Ⅱ", "II" -> "II";
            case "Ⅲ", "III" -> "III";
            case "Ⅳ", "IV" -> "IV";
            default -> raw;
        };
    }

    /** 结案后不再改名称、位置或记步骤。再进入某个阶段走确认，不走这里。 */
    private static void assertOpen(EntityRespDTO event) {
        if (EmergencyCommandFields.STATUS_CLOSED.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "这起事件已经结案");
        }
    }

    private record ParsedStep(
            EntityRespDTO event, String planId, String level, String nodeKey, String reportFormId) {
    }

    /** 按编号取事件。登录人看不到这起事件时 403，指挥、周边资源都从这里进。 */
    private EntityRespDTO requireEvent(String eventId) {
        Long id = parseId(eventId, "事件编号不正确");
        records.assertVisible(EmergencyCommandFields.EVENT_CATALOG, id);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(404, "应急事件不存在");
        }
        return event;
    }

    /**
     * 接报 / 告警转入前核对：应急事件与应急预案各有且仅有一个可写型号。
     * 缺型号或步骤结构一律报错，不在运行时插入。
     */
    private void requireWritableModels() {
        requireUniqueWritableModel(EmergencyCommandFields.EVENT_CATALOG, "应急事件");
        requireUniqueWritableModel(EmergencyCommandFields.PLAN_CATALOG, "应急预案");
    }

    /**
     * 状态与脉络改写走动态数据管理的业务操作。本服务入口已经做过预案与步骤校验，故用可信入口。
     */
    private void runOp(Long entityId, String operationCode, Map<String, Object> inputs) {
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, entityId, operationCode, inputs);
    }

    /**
     * 新建一起事件并提交接报或转入操作。
     * 两步分属两次调用，操作失败时撤回刚建的事件再把原错误抛出，页面看到的仍是操作给的提示。
     *
     * @param placement 要写进专用列的所属场站、所属管线段、中心点；没有就传空表
     */
    private Long createEvent(String name, Map<String, Object> custom, Map<String, Object> placement,
                             String operationCode, Map<String, Object> inputs) {
        Long id = records.create(EmergencyCommandFields.EVENT_CATALOG,
                writableModelCode(EmergencyCommandFields.EVENT_CATALOG, "应急事件"), name, custom, placement);
        try {
            runOp(id, operationCode, inputs);
        } catch (RuntimeException ex) {
            records.delete(id, EmergencyCommandFields.EVENT_CATALOG);
            throw ex;
        }
        return id;
    }

    /**
     * 目录上必须已有唯一可写型号。没有或有多个都拒绝；禁止运行时 ensure 插入。
     */
    private void requireUniqueWritableModel(String catalog, String catalogName) {
        writableModelCode(catalog, catalogName);
    }

    private String writableModelCode(String catalog, String catalogName) {
        List<EntityModelDTO> models = records.listModels(catalog);
        if (models.isEmpty()) {
            throw new ServiceException(400, "请先开通应急业务并配置预案型号");
        }
        if (models.size() > 1) {
            throw new ServiceException(400, catalogName + "有多个型号，不能确定写入哪一个");
        }
        return models.get(0).getCode();
    }

    /**
     * 只改这次带上的字段，其余字段由动态数据管理按原值保留。
     *
     * @param custom 要改的型号字段；值为 null 表示清空这一栏
     */
    private void save(EntityRespDTO current, String catalog, Map<String, Object> custom) {
        save(current, catalog, null, custom, Map.of());
    }

    /**
     * @param name 改名时传新名称；不改名传 null
     * @param baseChanges 这次要改的专用列（中心点等）
     */
    private void save(EntityRespDTO current, String catalog, String name,
                      Map<String, Object> custom, Map<String, Object> baseChanges) {
        records.update(current.getId(), catalog, name, custom, baseChanges);
    }

    private List<EntityRespDTO> match(String catalog, Map<String, Object> filters) {
        PageResult<EntityRespDTO> page = records.pageByFields(catalog, filters, 1, MATCH_PAGE_SIZE);
        List<EntityRespDTO> list = page == null || page.getList() == null ? List.of() : page.getList();
        long total = page == null || page.getTotal() == null ? list.size() : page.getTotal();
        if (total > list.size()) {
            throw new ServiceException(400, "匹配记录超过一页，不能确定唯一结果");
        }
        return list;
    }

    private EmergencyCommandEventRespVO toEvent(EntityRespDTO entity) {
        EmergencyCommandEventRespVO row = new EmergencyCommandEventRespVO();
        row.setId(String.valueOf(entity.getId()));
        row.setName(RecordFields.name(entity));
        row.setAlertId(text(field(entity, EmergencyCommandFields.ALERT_ID)));
        row.setEventStatus(text(field(entity, EmergencyCommandFields.EVENT_STATUS)));
        Object real = field(entity, EmergencyCommandFields.JUDGED_REAL);
        if (real instanceof Boolean judged) {
            row.setJudgedReal(judged);
        }
        row.setEventType(text(field(entity, EmergencyCommandFields.EVENT_TYPE)));
        row.setResponseLevel(text(field(entity, EmergencyCommandFields.RESPONSE_LEVEL)));
        row.setJudgeComment(text(field(entity, EmergencyCommandFields.JUDGE_COMMENT)));
        row.setAssessTime(text(field(entity, EmergencyCommandFields.ASSESS_TIME)));
        row.setTriggerTime(text(field(entity, EmergencyCommandFields.TRIGGER_TIME)));
        row.setCreateTime(entity.getCreateTime() == null ? "" : entity.getCreateTime().toString());
        row.setFacilityId(refId(field(entity, FacilityOwningFieldCodes.FIELD_CODE)));
        row.setPipelineSegmentId(refId(field(entity, EmergencyCommandFields.PIPELINE_SEGMENT)));
        row.setLongitude(number(field(entity, EmergencyCommandFields.LONGITUDE)));
        row.setLatitude(number(field(entity, EmergencyCommandFields.LATITUDE)));
        row.setLocationText(text(field(entity, EmergencyCommandFields.LOCATION_TEXT)));
        row.setOccurredAt(text(field(entity, EmergencyCommandFields.OCCURRED_AT)));
        row.setIntakeNote(text(field(entity, EmergencyCommandFields.INTAKE_NOTE)));
        row.setIntakePhotos(readPhotos(field(entity, EmergencyCommandFields.INTAKE_PHOTOS)));
        row.setCaseStatus(text(field(entity, EmergencyCommandFields.CASE_STATUS)));
        row.setFlowNodeId(text(field(entity, EmergencyCommandFields.FLOW_NODE_ID)));
        return row;
    }

    /**
     * 指挥机构读预案上的常设部门和职务，不等响应启动。
     * 席位上还没有人时，按这座场站或管线段所属组织往上的人员配置带出人，不写回事件。三列各带各的人。
     * 启动之后抄到事件上的那份，给现场工作组指派使用。不再整组选人。
     */
    private void fillCommandOrg(EmergencyCommandDetailRespVO detail, EntityRespDTO event, EntityRespDTO plan, String level) {
        if (plan == null) {
            detail.setCommandOrgGap("还没选定预案");
        } else {
            EmergencyCommandOrg.Shown standing = EmergencyCommandOrg.standing(
                    field(plan, EmergencyCommandFields.COMMAND_ORG_TEMPLATE), level);
            emergencyCommandOrgService.fillStandingHolders(standing.groups(), event);
            detail.setCommandOrg(standing.groups());
            detail.setCommandLinks(standing.links());
            detail.setCommandOrgGap(standing.gap());
        }
        EmergencyCommandOrg.Shown group = emergencyCommandOrgService.show(event, level);
        detail.setCommandGroup(group.groups());
        detail.setCommandGroupGap(group.gap());
    }

    private static JSONObject asPack(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof String text) {
            return text.isBlank() ? null : JSONObject.parseObject(text);
        }
        return JSONObject.parseObject(com.alibaba.fastjson2.JSON.toJSONString(raw));
    }

    private static Long parseId(String raw, String message) {
        if (!StringUtils.hasText(raw)) {
            throw new ServiceException(400, message);
        }
        try {
            return Long.valueOf(raw.trim());
        } catch (NumberFormatException ex) {
            throw new ServiceException(400, message);
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /** 脉络上这一次实际发给的对象。旧记录没有这一项时是空列表。 */
    private static List<String> textList(Object raw) {
        if (!(raw instanceof JSONArray) && !(raw instanceof List<?>)) {
            return List.of();
        }
        List<?> source = raw instanceof JSONArray array ? array : (List<?>) raw;
        List<String> names = new ArrayList<>();
        for (Object item : source) {
            String name = text(item);
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return names;
    }

    /** 引用字段在详情里可能是编号，也可能是带名称的引用对象 {id, name}；这里只取编号。 */
    private static String refId(Object raw) {
        if (raw instanceof Map<?, ?> ref) {
            return text(ref.get("id"));
        }
        return text(raw);
    }

    private static Double number(Object raw) {
        if (raw instanceof Number value) {
            return value.doubleValue();
        }
        if (raw instanceof String value && StringUtils.hasText(value)) {
            try {
                return Double.valueOf(value.trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    /**
     * 按应急事件目录的归属声明写入。
     * 告警记录上同一栏已有编号时用告警上的。没有时用提交里的这一栏。
     * 声明里没有的字段不写入。必填的声明没值就拒绝。
     */
    private void applyDeclaredOwnership(Map<String, Object> placement, Map<String, String> submitted, EntityRespDTO alarm) {
        for (OwnershipDeclarationDTO view : records.ownershipDeclarations(EmergencyCommandFields.EVENT_CATALOG)) {
            String field = view.getFieldCode();
            if (!StringUtils.hasText(field)) {
                continue;
            }
            field = field.trim();
            Long fromAlarm = alarm == null ? null : owningId(alarm, field);
            if (fromAlarm != null) {
                placement.put(field, fromAlarm);
                continue;
            }
            String raw = submitted == null ? null : submitted.get(field);
            if (Boolean.TRUE.equals(view.getRequired()) && !StringUtils.hasText(raw)) {
                throw new ServiceException(400, view.getFieldName() + "不能为空");
            }
            putOptionalId(placement, field, raw, view.getFieldName() + "不正确");
        }
    }

    private EntityRespDTO loadAlert(String alertId) {
        if (!StringUtils.hasText(alertId)) {
            return null;
        }
        EntityRespDTO byCode = records.getByCode(alertId.trim(), "alarm");
        if (byCode != null) {
            return byCode;
        }
        try {
            long id = Long.parseLong(alertId.trim());
            return id > 0 ? records.get(id, "alarm") : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long owningId(EntityRespDTO alarm, String fieldCode) {
        Object raw = alarm.getBaseFields() == null ? null : alarm.getBaseFields().get(fieldCode);
        if (raw == null && alarm.getCustomFields() != null) {
            raw = alarm.getCustomFields().get(fieldCode);
        }
        return FacilityOwningFieldCodes.extractId(raw);
    }

    private static void putOptionalId(Map<String, Object> base, String fieldCode, String raw, String message) {
        if (StringUtils.hasText(raw)) {
            base.put(fieldCode, parseId(raw, message));
        }
    }

    /** 事故经过。过长就拒绝，不截断。 */
    private static String intakeNote(String raw) {
        String note = raw.trim();
        if (note.length() > 4000) {
            throw new ServiceException(400, "事故经过不能超过 4000 字");
        }
        return note;
    }

    private static List<String> readPhotos(Object raw) {
        List<String> photos = new ArrayList<>();
        if (raw instanceof JSONArray array) {
            for (int i = 0; i < array.size(); i++) {
                String url = text(array.get(i));
                if (StringUtils.hasText(url)) {
                    photos.add(url);
                }
            }
            return photos;
        }
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                String url = text(item);
                if (StringUtils.hasText(url)) {
                    photos.add(url);
                }
            }
        }
        return photos;
    }

    /** 接报填写的发生时间。空着就用接报这一刻。格式不对就拒绝，不另编一个时间。 */
    private static String occurAt(String raw, String now) {
        String value = text(raw);
        if (!StringUtils.hasText(value)) {
            return now;
        }
        try {
            LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (DateTimeParseException ex) {
            throw new ServiceException(400, "发生时间格式应为 yyyy-MM-dd HH:mm:ss");
        }
        return value;
    }

    /** 照片地址。最多 9 张。只接受已经上传得到的地址。 */
    private static List<String> photoUrls(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        if (raw.size() > 9) {
            throw new ServiceException(400, "照片最多 9 张");
        }
        List<String> urls = new ArrayList<>();
        for (String item : raw) {
            String url = text(item);
            if (!StringUtils.hasText(url) || url.length() > 1000) {
                throw new ServiceException(400, "照片地址不正确");
            }
            String lower = url.toLowerCase();
            if (lower.startsWith("javascript:") || lower.startsWith("data:")) {
                throw new ServiceException(400, "照片地址不正确");
            }
            urls.add(url);
        }
        return urls;
    }

    private static void putCenter(Map<String, Object> base, Double longitude, Double latitude, String locationText) {
        base.put(EmergencyCommandFields.LONGITUDE, longitude);
        base.put(EmergencyCommandFields.LATITUDE, latitude);
        base.put(EmergencyCommandFields.LOCATION_TEXT, StringUtils.hasText(locationText) ? locationText.trim() : null);
    }
}
