package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class EmergencyCommandTimelineRespVO {

    @Schema(description = "这条记录的编号")
    private String recordId;

    @Schema(description = "intake、assess、start_plan、level_change、step_started、step_completed、submit_report、report_due、report_on_time、report_overdue、enter_aftermath、close_case、command_seat")
    private String kind;

    @Schema(description = "发生时间")
    private String at;

    @Schema(description = "步骤所属级别。预警为 warning")
    private String level;

    @Schema(description = "预案步骤编号")
    private String nodeKey;

    @Schema(description = "从预案读出的步骤说明。脉络本身不存这句话")
    private String description;

    @Schema(description = "级别变化前")
    private String fromLevel;

    @Schema(description = "级别变化后")
    private String toLevel;

    @Schema(description = "这次上报用的信息表")
    private String reportFormId;

    @Schema(description = "这一次实际发给的对象。只有信息上报才有")
    private List<String> recipients;

    @Schema(description = "这条记录当时的预案")
    private String planId;

    @Schema(description = "接报来源。alert 为告警转入，manual 为人工接报")
    private String source;

    @Schema(description = "接报时的事件名称")
    private String summary;

    @Schema(description = "这次研判写下的意见")
    private String comment;

    @Schema(description = "确定人员的席位所在的指挥组")
    private String groupName;

    @Schema(description = "确定人员的席位")
    private String role;

    @Schema(description = "名单。现场工作组指派写在这里。以前的成立记录也留在这里")
    private String roster;

    @Schema(description = "应急会议的会议号")
    private String meetingNo;

    @Schema(description = "上报提醒的主题。只有时限记录才有")
    private String subject;

    @Schema(description = "服务器写下的上报截止时刻")
    private String deadline;

    @Schema(description = "指令单签发人")
    private String issuer;

    @Schema(description = "指令单签发时间")
    private String issuedAt;

    @Schema(description = "指令单传令人")
    private String transmitter;

    @Schema(description = "指令单传令时间")
    private String transmittedAt;

    @Schema(description = "指令单命令内容")
    private String orderContent;

    @Schema(description = "指令单受理单位")
    private String receiveOrg;

    @Schema(description = "指令单受令单位")
    private String receiveUnit;

    @Schema(description = "指令单受令人")
    private String receiver;

    @Schema(description = "指令单受令时间")
    private String receivedAt;

    @Schema(description = "指令单备注")
    private String remark;

    @Schema(description = "指令单填表人")
    private String filler;

    @Schema(description = "指令单审核人")
    private String reviewer;

    @Schema(description = "指令单审核时间")
    private String reviewedAt;

    @Schema(description = "指令单审核人签名")
    private String signature;
}
