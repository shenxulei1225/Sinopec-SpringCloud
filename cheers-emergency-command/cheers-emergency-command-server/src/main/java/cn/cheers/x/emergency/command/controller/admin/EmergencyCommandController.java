package cn.cheers.x.emergency.command.controller.admin;

import cn.cheers.x.framework.common.pojo.CommonResult;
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
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandLocateReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyNearbyResourceRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyResourceGapRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandPlanRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRenameReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandReviseIntakeReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOwnershipFieldRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOwningUnitRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOrgLevelRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOrgLevelSaveReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStartReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandSubmitReportReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.InformationReportDraftRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.InformationReportItemRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.InformationReportSubmitReqVO;
import cn.cheers.x.emergency.command.service.EmergencyCommandFields;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyGroupPlanStepsReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyStockConfirmReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyStockIssueReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderDraftRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderIssueReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderSignReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderSignTicketReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderSignTicketRespVO;
import cn.cheers.x.emergency.command.service.EmergencyCommandService;
import cn.cheers.x.emergency.command.service.EmergencyOrgLevelService;
import cn.cheers.x.emergency.command.service.ResponseOrderSignTicketService;
import cn.cheers.x.emergency.command.service.ResponseOrderService;
import cn.cheers.x.emergency.command.service.StockInoutService;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssignFieldReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssignHeadReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssignSeatReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStandInReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgPersonRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandMoveFlowReqVO;
import cn.cheers.x.emergency.command.service.EmergencyCommandFlowService;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRosterSaveReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRosterSeatRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRosterUnitRespVO;
import cn.cheers.x.emergency.command.service.EmergencyCommandOrgService;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandNodeDutyRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandNodeDutySaveReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandNodeSaveReqVO;
import cn.cheers.x.emergency.command.service.EmergencyCommandNodeDutyService;
import cn.cheers.x.emergency.command.service.EmergencyCommandRosterService;
import cn.cheers.x.emergency.command.controller.admin.vo.DrivingRouteRespVO;
import cn.cheers.x.emergency.command.service.EmergencyNearbyResourceQueryService;
import cn.cheers.x.emergency.command.service.driving.DrivingRouteQueryService;
import cn.cheers.x.emergency.command.service.EmergencyResourceGapQueryService;
import cn.cheers.x.emergency.command.service.InformationReportAssistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 应急指挥入口。
 *
 * 管什么：研判选定预案、按事件上的预案启动、完成步骤、上报、改变级别、改事件名称、结案。
 * 也读事件周边名单，以及点路径规划之后的驾车路线。
 * 不管什么：预案怎么编写。预案在应急预案目录里维护。站场自定义路网的最短路不在这里算。
 * 禁止：启动时复制步骤，或按事件分类另找一份预案。驾车路线没有返回时改画直线。
 */
@Tag(name = "管理后台 - 应急指挥")
@RestController
@RequestMapping("/emergency-command")
@Validated
public class EmergencyCommandController {

    @Resource
    private EmergencyCommandService emergencyCommandService;
    @Resource
    private StockInoutService stockInoutService;
    @Resource
    private ResponseOrderService responseOrderService;
    @Resource
    private ResponseOrderSignTicketService signTickets;
    @Resource
    private EmergencyNearbyResourceQueryService emergencyNearbyResourceQueryService;
    @Resource
    private DrivingRouteQueryService drivingRouteQueryService;
    @Resource
    private EmergencyResourceGapQueryService emergencyResourceGapQueryService;
    @Resource
    private EmergencyCommandOrgService emergencyCommandOrgService;
    @Resource
    private EmergencyCommandRosterService emergencyCommandRosterService;
    @Resource
    private EmergencyOrgLevelService emergencyOrgLevelService;
    @Resource
    private EmergencyCommandNodeDutyService emergencyCommandNodeDutyService;
    @Resource
    private EmergencyCommandFlowService emergencyCommandFlowService;
    @Resource
    private InformationReportAssistService informationReportAssistService;

    @GetMapping("/events")
    @Operation(summary = "应急事件列表")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<PageResult<EmergencyCommandEventRespVO>> pageEvents(
            @RequestParam(value = "eventStatus", required = false) String eventStatus,
            @RequestParam(value = "eventType", required = false) String eventType,
            @RequestParam(value = "pageNo", required = false) Integer pageNo,
            @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return success(emergencyCommandService.pageEvents(eventStatus, eventType, pageNo, pageSize));
    }

    @GetMapping("/event")
    @Operation(summary = "应急事件详情")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<EmergencyCommandEventRespVO> getEvent(@RequestParam("eventId") String eventId) {
        return success(emergencyCommandService.getEvent(eventId));
    }

    @GetMapping("/ownership-fields")
    @Operation(summary = "接报要填的归属", description = "按当前租户对应急事件目录的归属声明返回。没有声明时为空，页面不出现场站或管线")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<List<EmergencyOwnershipFieldRespVO>> ownershipFields() {
        return success(emergencyCommandService.listOwnershipFields());
    }

    @GetMapping("/owning-unit")
    @Operation(summary = "从管线段或场站读所属单位", description = "读管线段或场站已经写下的所属组织，再往上找到设成所属单位的那一家。不写入事件。")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<EmergencyOwningUnitRespVO> owningUnit(
            @RequestParam(value = "pipelineSegmentId", required = false) Long pipelineSegmentId,
            @RequestParam(value = "facilityId", required = false) Long facilityId) {
        return success(emergencyCommandService.owningUnit(pipelineSegmentId, facilityId));
    }

    @PostMapping("/intake")
    @Operation(summary = "人工接报，新建待研判事件")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'create')")
    public CommonResult<String> intake(@Valid @RequestBody EmergencyCommandIntakeReqVO reqVO) {
        return success(emergencyCommandService.intake(reqVO));
    }

    @PostMapping("/from-alert")
    @Operation(summary = "告警转入应急事件")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'create')")
    public CommonResult<String> openFromAlert(@Valid @RequestBody EmergencyCommandFromAlertReqVO reqVO) {
        return success(emergencyCommandService.openFromAlert(reqVO));
    }

    @PostMapping("/rename")
    @Operation(summary = "改事件名称", description = "只改这一条事件的名称。已结案拒绝。不改预案，不改脉络")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> rename(@Valid @RequestBody EmergencyCommandRenameReqVO reqVO) {
        emergencyCommandService.rename(reqVO);
        return success(true);
    }

    @PostMapping("/revise-intake")
    @Operation(summary = "改正接报经过和照片", description = "只在待研判时改。不改名称、位置和发生时间")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> reviseIntake(@Valid @RequestBody EmergencyCommandReviseIntakeReqVO reqVO) {
        emergencyCommandService.reviseIntake(reqVO);
        return success(true);
    }

    @PostMapping("/locate")
    @Operation(summary = "补上或改正事件中心点", description = "告警转入的事件没有位置，补上后才能看周边资源")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> locate(@Valid @RequestBody EmergencyCommandLocateReqVO reqVO) {
        emergencyCommandService.locate(reqVO);
        return success(true);
    }

    @GetMapping("/nearby-resources")
    @Operation(summary = "事件周边的资源名单",
            description = "以事件中心为圆心按直线距离从近到远列出一本目录。"
                    + "catalog 取应急资源、外部救援资源或应急队伍，不传则打开应急资源。"
                    + "能看到这起事件的人就能看到这个范围内的记录，不按所属场站或登录人的数据范围收窄。半径必填，不提供不限距离")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<List<EmergencyNearbyResourceRespVO>> nearbyResources(
            @RequestParam("eventId") String eventId,
            @RequestParam(value = "radiusKm", required = false) Double radiusKm,
            @RequestParam(value = "catalog", required = false) String catalog) {
        return success(emergencyNearbyResourceQueryService.listNearby(eventId, radiusKm, catalog));
    }

    @GetMapping("/driving-route")
    @Operation(summary = "事件位置到一处资源的驾车路线",
            description = "只读。名单上的公里数仍按直线距离。"
                    + "这里返回沿路折线、米数和秒数。密钥在 GIS 管理里填写。没有配置或没有规划出路线时直接说明，不改用直线。")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<DrivingRouteRespVO> drivingRoute(
            @RequestParam("originLongitude") Double originLongitude,
            @RequestParam("originLatitude") Double originLatitude,
            @RequestParam("destinationLongitude") Double destinationLongitude,
            @RequestParam("destinationLatitude") Double destinationLatitude) {
        return success(drivingRouteQueryService.plan(
                originLongitude, originLatitude, destinationLongitude, destinationLatitude));
    }

    @GetMapping("/resource-gap")
    @Operation(summary = "预案资源对照",
            description = "这起事件选定预案的资源要求，逐行列出应有、现有、缺口。"
                    + "现有只算事件所属场站里的站内应急资源，所属场站按两本目录在数据管理方式里的声明读。只读")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<EmergencyResourceGapRespVO> resourceGap(@RequestParam("eventId") String eventId) {
        return success(emergencyResourceGapQueryService.compare(eventId));
    }

    @PostMapping("/confirm-judgement")
    @Operation(summary = "确认研判。待研判时写入预案和级别；已确认的须在弹框里再次确认才改")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> confirmJudgement(@Valid @RequestBody EmergencyCommandJudgementReqVO reqVO) {
        emergencyCommandService.confirmJudgement(reqVO);
        return success(true);
    }

    @PostMapping("/assess")
    @Operation(summary = "研判应急事件")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> assess(@Valid @RequestBody EmergencyCommandAssessReqVO reqVO) {
        emergencyCommandService.assess(reqVO);
        return success(true);
    }

    @GetMapping("/plans")
    @Operation(summary = "研判可选的已发布预案")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<List<EmergencyCommandPlanRespVO>> plans() {
        return success(emergencyCommandService.listPlans());
    }

    @PostMapping("/start")
    @Operation(summary = "按事件上已选定的预案启动响应")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<String> start(@Valid @RequestBody EmergencyCommandStartReqVO reqVO) {
        return success(emergencyCommandService.start(reqVO));
    }

    @PostMapping("/change-level")
    @Operation(summary = "改变当前响应级别，原级别的完成和上报仍保留")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> changeLevel(@Valid @RequestBody EmergencyCommandChangeLevelReqVO reqVO) {
        emergencyCommandService.changeLevel(reqVO);
        return success(true);
    }

    @PostMapping("/submit-report")
    @Operation(summary = "记下某一步的信息上报，级别可以是已经离开的级别")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> submitReport(@Valid @RequestBody EmergencyCommandSubmitReportReqVO reqVO) {
        emergencyCommandService.submitReport(reqVO);
        return success(true);
    }

    @GetMapping("/information-reports")
    @Operation(summary = "列出这起事件所选预案的信息上报安排")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<List<InformationReportItemRespVO>> informationReports(@RequestParam("eventId") String eventId) {
        return success(informationReportAssistService.list(eventId));
    }

    @GetMapping("/information-report")
    @Operation(summary = "按预案上的一行打开信息表，并填上这起事件已经有的内容")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<InformationReportDraftRespVO> informationReport(
            @RequestParam("eventId") String eventId,
            @RequestParam("code") String code,
            @RequestParam(value = "recordId", required = false) String recordId) {
        return success(informationReportAssistService.draft(eventId, code, recordId));
    }

    @PostMapping("/information-report")
    @Operation(summary = "按预案上的一行提交信息上报，记在这起事件上")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> submitInformationReport(@Valid @RequestBody InformationReportSubmitReqVO reqVO) {
        informationReportAssistService.submit(reqVO);
        return success(true);
    }

    @PostMapping("/flow/move")
    @Operation(summary = "记下这起事件在流程图上停住的框",
            description = "不改事件阶段。框必须在这份预案的流程图上。事项只接受这个框上已经写好的一条")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> moveFlow(@Valid @RequestBody EmergencyCommandMoveFlowReqVO reqVO) {
        emergencyCommandFlowService.move(reqVO);
        return success(true);
    }

    @PostMapping("/command-org/assign-head")
    @Operation(summary = "调整一个部门的负责人",
            description = "只换这一格的人，不改预案，也不改场站上的任职。响应中或后期处置时可选。人员编号空着表示清空")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> assignCommandHead(@Valid @RequestBody EmergencyCommandAssignHeadReqVO reqVO) {
        emergencyCommandOrgService.assignHead(reqVO);
        return success(true);
    }

    @PostMapping("/command-org/stand-in")
    @Operation(summary = "人员配置的一列不再对换两个人",
            description = "分管领导、主要负责人、负责人各是一列。这一列不是正好两位时拒绝。不改预案，也不改职务任职")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> standIn(@Valid @RequestBody EmergencyCommandStandInReqVO reqVO) {
        emergencyCommandOrgService.standIn(reqVO);
        return success(true);
    }

    @PostMapping("/command-org/assign-seat")
    @Operation(summary = "给指挥组的一个席位选定人员",
            description = "只换这一个席位的人，不改预案和别的席位。响应中或后期处置时可选。人员是用户目录的编号，空列表表示清空")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> assignCommandSeat(@Valid @RequestBody EmergencyCommandAssignSeatReqVO reqVO) {
        emergencyCommandOrgService.assign(reqVO);
        return success(true);
    }

    @PostMapping("/command-org/assign-field-group")
    @Operation(summary = "指派现场工作组",
            description = "只写这一起事件的现场工作组。I 级和 II 级才能指派。不改预案，也不改应急指挥人员配置")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> assignFieldGroup(@Valid @RequestBody EmergencyCommandAssignFieldReqVO reqVO) {
        emergencyCommandOrgService.assignFieldGroup(reqVO);
        return success(true);
    }

    @GetMapping("/org-levels")
    @Operation(summary = "已经设过的机构层级")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'query')")
    public CommonResult<List<EmergencyOrgLevelRespVO>> orgLevels() {
        return success(emergencyOrgLevelService.list());
    }

    @PutMapping("/org-level")
    @Operation(summary = "设置一个组织节点的机构层级", description = "级别空着就清除。不改组织机构那条记录")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> saveOrgLevel(@Valid @RequestBody EmergencyOrgLevelSaveReqVO reqVO) {
        emergencyOrgLevelService.save(reqVO.getOrganizationId(), reqVO.getLevel());
        return success(true);
    }

    @GetMapping("/command-roster/units")
    @Operation(summary = "可配置应急指挥人员的管理单元", description = "集团、公司，以及直接挂在公司下面的所属单位。打开页面不写数据")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'query')")
    public CommonResult<List<EmergencyCommandRosterUnitRespVO>> rosterUnits() {
        return success(emergencyCommandRosterService.units());
    }

    @GetMapping("/command-roster/board")
    @Operation(summary = "这个单位各部门在各预案上的 A 岗和 B 岗", description = "列出这个单位的全部部门。还没选职务的也列出。不补空行")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'query')")
    public CommonResult<List<EmergencyCommandRosterSeatRespVO>> rosterBoard(
            @RequestParam("registry") String registry, @RequestParam("unitId") Long unitId) {
        return success(emergencyCommandRosterService.board(registry, unitId));
    }

    @GetMapping("/command-roster/department-people")
    @Operation(summary = "这个管理单元下各部门的人员",
            description = "集团和公司按部门名称列出这个组织下该部门的人。所属单位和场站的现场工作组列出这座场站或这个单位下各部门的人。不搜全部用户，打开页面不写数据")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'query')")
    public CommonResult<Map<String, List<EmergencyCommandOrgPersonRespVO>>> departmentPeople(
            @RequestParam("registry") String registry, @RequestParam("unitId") Long unitId) {
        return success(emergencyCommandRosterService.departmentPeople(registry, unitId));
    }

    @PostMapping("/command-roster/save")
    @Operation(summary = "保存一个部门的 A 岗和 B 岗职务", description = "两个职务都空时删除这一行。不改预案，不改职务任职")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> saveRoster(@Valid @RequestBody EmergencyCommandRosterSaveReqVO reqVO) {
        emergencyCommandRosterService.save(reqVO);
        return success(true);
    }

    @GetMapping("/command-node-duties")
    @Operation(summary = "小组和部门已经建好的职务", description = "预案上的职务下拉读这份名单。打开不写数据")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'query')")
    public CommonResult<List<EmergencyCommandNodeDutyRespVO>> commandNodeDuties() {
        return success(emergencyCommandNodeDutyService.list());
    }

    @PostMapping("/command-node-duties/rename")
    @Operation(summary = "改一条职务的名称")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> renameCommandNodeDuty(
            @RequestParam("id") Long id, @RequestParam("name") String name) {
        emergencyCommandNodeDutyService.renameDuty(id, name);
        return success(true);
    }

    @PostMapping("/command-node-duties/node")
    @Operation(summary = "新增一个节点")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> addCommandNode(@Valid @RequestBody EmergencyCommandNodeSaveReqVO reqVO) {
        emergencyCommandNodeDutyService.addNode(reqVO);
        return success(true);
    }

    @PostMapping("/command-node-duties/duty")
    @Operation(summary = "给一个节点加一条职务")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> addCommandNodeDuty(@Valid @RequestBody EmergencyCommandNodeDutySaveReqVO reqVO) {
        emergencyCommandNodeDutyService.addDuty(reqVO);
        return success(true);
    }

    @PostMapping("/command-node-duties/repeatable")
    @Operation(summary = "改这条职务能不能加多条")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> setCommandNodeDutyRepeatable(
            @RequestParam("id") Long id, @RequestParam("repeatable") boolean repeatable) {
        emergencyCommandNodeDutyService.setRepeatable(id, repeatable);
        return success(true);
    }

    @PostMapping("/command-node-duties/delete-duty")
    @Operation(summary = "删掉一条职务")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> deleteCommandNodeDuty(@RequestParam("id") Long id) {
        emergencyCommandNodeDutyService.deleteDuty(id);
        return success(true);
    }

    @PostMapping("/command-node-duties/delete-node")
    @Operation(summary = "删掉一个节点和它的职务")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> deleteCommandNode(@RequestParam("id") Long id) {
        emergencyCommandNodeDutyService.deleteNode(id);
        return success(true);
    }

    @GetMapping("/command-org/people")
    @Operation(summary = "选指挥组人员时按姓名搜人", description = "搜用户目录里启用的人，最多 20 条。关键字为空时返回空列表")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<List<EmergencyCommandOrgPersonRespVO>> searchCommandPeople(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return success(emergencyCommandOrgService.searchPeople(keyword));
    }

    @GetMapping("/detail")
    @Operation(summary = "指挥页：事件和已启动的响应步骤")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<EmergencyCommandDetailRespVO> detail(@RequestParam("eventId") String eventId) {
        return success(emergencyCommandService.detail(eventId));
    }

    @PostMapping("/start-step")
    @Operation(summary = "开始执行响应上的一步")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> startStep(@Valid @RequestBody EmergencyCommandCompleteStepReqVO reqVO) {
        emergencyCommandService.startStep(reqVO);
        return success(true);
    }

    @PostMapping("/complete-step")
    @Operation(summary = "完成响应上的一步")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> completeStep(@Valid @RequestBody EmergencyCommandCompleteStepReqVO reqVO) {
        emergencyCommandService.completeStep(reqVO);
        return success(true);
    }

    @GetMapping("/response-order")
    @Operation(summary = "打开下达启动或宣布解除的指令单。签发人没有就空着")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<ResponseOrderDraftRespVO> responseOrder(
            @RequestParam("eventId") String eventId,
            @RequestParam("level") String level,
            @RequestParam("nodeKey") String nodeKey) {
        return success(responseOrderService.draft(eventId, level, nodeKey));
    }

    @PostMapping("/response-order")
    @Operation(summary = "核对后发出指令单，记在这起事件上")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> issueResponseOrder(@Valid @RequestBody ResponseOrderIssueReqVO reqVO) {
        responseOrderService.issue(reqVO);
        return success(true);
    }

    @PostMapping("/response-order/sign-ticket")
    @Operation(summary = "给选定的审核人出一张签署码")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<ResponseOrderSignTicketRespVO> openResponseOrderSignTicket(
            @Valid @RequestBody ResponseOrderSignTicketReqVO reqVO) {
        ResponseOrderSignTicketRespVO ticket = new ResponseOrderSignTicketRespVO();
        ticket.setToken(responseOrderService.openSignTicket(reqVO));
        return success(ticket);
    }

    /** 手机扫开签署码时读取。不要求指挥页的登录。码本身就是这一次的凭证。 */
    @GetMapping("/response-order/sign-ticket")
    @Operation(summary = "查看这一张签署码。还没签时签名为空")
    public CommonResult<ResponseOrderSignTicketRespVO> readResponseOrderSignTicket(@RequestParam("token") String token) {
        ResponseOrderSignTicketService.Ticket ticket = signTickets.view(token);
        ResponseOrderSignTicketRespVO view = new ResponseOrderSignTicketRespVO();
        view.setReviewer(ticket.reviewer());
        view.setImage(ticket.image());
        view.setReviewedAt(ticket.reviewedAt());
        return success(view);
    }

    /** 手机交回手写签名。不要求指挥页的登录。 */
    @PostMapping("/response-order/sign")
    @Operation(summary = "审核人扫码后交回手写签名")
    public CommonResult<ResponseOrderSignTicketRespVO> signResponseOrder(@Valid @RequestBody ResponseOrderSignReqVO reqVO) {
        ResponseOrderSignTicketRespVO signed = new ResponseOrderSignTicketRespVO();
        signed.setReviewedAt(signTickets.sign(reqVO.getToken(), reqVO.getImage()));
        return success(signed);
    }

    @PostMapping("/set-step-status")
    @Operation(summary = "改选一步的状态。可以改回未完成、执行中或已完成")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> setStepStatus(@Valid @RequestBody EmergencyCommandSetStepStatusReqVO reqVO) {
        emergencyCommandService.setStepStatus(reqVO);
        return success(true);
    }

    @PostMapping("/stock-issue")
    @Operation(summary = "在挂了出入库的响应步骤上写出库单")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> stockIssue(@Valid @RequestBody EmergencyStockIssueReqVO reqVO) {
        stockInoutService.issue(reqVO);
        return success(true);
    }

    @PostMapping("/stock-confirm")
    @Operation(summary = "装车确认。标签一致后扣可用数量")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<String> stockConfirm(@Valid @RequestBody EmergencyStockConfirmReqVO reqVO) {
        return success(stockInoutService.confirm(reqVO));
    }

    @PostMapping("/plan/group-steps")
    @Operation(summary = "集团读入预案步骤正文。不改本地挂载")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.PLAN_CATALOG + "', 'update')")
    public CommonResult<Boolean> replaceGroupSteps(@Valid @RequestBody EmergencyGroupPlanStepsReqVO reqVO) {
        stockInoutService.replaceGroupSteps(reqVO);
        return success(true);
    }

    @PostMapping("/close")
    @Operation(summary = "结案。后期处置之后把这起事件标成已结案")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> close(@Valid @RequestBody EmergencyCommandCloseReqVO reqVO) {
        emergencyCommandService.closeCase(reqVO);
        return success(true);
    }
}
