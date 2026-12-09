package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EmergencyCommandReportAlarmRespVO {

    @Schema(description = "步骤所属级别。预警为 warning")
    private String level;

    @Schema(description = "预案步骤编号")
    private String nodeKey;

    @Schema(description = "指标名称。例如电话报告、书面报告")
    private String metricName;

    @Schema(description = "存在事件上的时限，单位分钟")
    private Long limitMinutes;

    @Schema(description = "起算。intake 是事件上报，initial_report 是第一次上报")
    private String anchor;

    @Schema(description = "待上报或已超时。由事件上已经写下的记录决定")
    private String status;

    @Schema(description = "服务器写下的截止时刻")
    private String deadline;

    @Schema(description = "待上报时，用服务器当前时刻和截止时刻算出的剩余分钟。已超时为空")
    private Long remainingMinutes;
}
