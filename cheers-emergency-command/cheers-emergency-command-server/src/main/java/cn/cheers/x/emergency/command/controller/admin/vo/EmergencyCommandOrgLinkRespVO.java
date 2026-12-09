package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 指挥图上一条已经定好方向的连线。箭头从起点指向终点。
 */
@Data
public class EmergencyCommandOrgLinkRespVO {

    @Schema(description = "这条连线的编号")
    private String id;

    @Schema(description = "起点框的编号")
    private String sourceId;

    @Schema(description = "终点框的编号。箭头指向这一框")
    private String targetId;

    @Schema(description = "lead 表示管理流程，实线。support 表示支持流程，虚线")
    private String kind;
}
