package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class EmergencyCommandDetailRespVO {

    private EmergencyCommandEventRespVO event;

    @Schema(description = "这起事件启动后的响应编号。尚未启动时为空")
    private String responseId;

    @Schema(description = "实际启动的预案编号。尚未启动、且该类型只有一份已发布预案时，也填这一份，便于指挥页显示")
    private String planId;

    @Schema(description = "当前使用的预案名称")
    private String planName;

    @Schema(description = "该事件类型下已发布的预案版本，供指挥页选择")
    private List<EmergencyCommandPlanRespVO> plans;

    @Schema(description = "实际启动的级别")
    private String responseLevel;

    @Schema(description = "响应启动时间")
    private String startedAt;

    @Schema(description = "响应上的步骤")
    private List<EmergencyCommandStepRespVO> steps;

    @Schema(description = "该类型预案每一级的步骤树。已启动的那一级带完成情况")
    private List<EmergencyCommandLevelRespVO> levels;

    @Schema(description = "预案上用户定义的阶段，按从先到后的顺序")
    private List<EmergencyCommandStageRespVO> stages;

    @Schema(description = "这起事件已经记下的启动、变级、完成和上报。换级后原级别的记录仍在")
    private List<EmergencyCommandTimelineRespVO> timeline;

    @Schema(description = "预案上这一级的常设指挥机构。只含部门和职务，不含人")
    private List<EmergencyCommandOrgGroupRespVO> commandOrg;

    @Schema(description = "当前等级已经定好方向的连线。没有这一列时，图仍按上下级画")
    private List<EmergencyCommandOrgLinkRespVO> commandLinks;

    @Schema(description = "指挥机构为什么还列不出来。能列出来时为空")
    private String commandOrgGap;

    @Schema(description = "响应启动后抄到事件上的指挥小组。成立时按职务选人")
    private List<EmergencyCommandOrgGroupRespVO> commandGroup;

    @Schema(description = "指挥小组为什么还不能成立。能选人时为空")
    private String commandGroupGap;

    @Schema(description = "这份预案上挂了出入库的响应步骤编号")
    private List<String> stockInoutNodeKeys;

    @Schema(description = "这份预案上挂了召开应急会议的步骤编号")
    private List<String> meetingNodeKeys;

    @Schema(description = "这份预案上挂了指派现场工作组的步骤编号")
    private List<String> fieldGroupNodeKeys;

    @Schema(description = "这一次事件上的出库单")
    private List<EmergencyStockSlipRespVO> stockInoutSlips;

    @Schema(description = "这起事件所用预案上的应急流程图。还没画时为空")
    private Object responseFlow;

    @Schema(description = "已经写下的上报提醒。待上报或已超时。没有时限时为空")
    private List<EmergencyCommandReportAlarmRespVO> reportAlarms;

    @Schema(description = "服务器当前时刻。指挥页用它和截止时刻算剩余时间")
    private String clockAt;
}
