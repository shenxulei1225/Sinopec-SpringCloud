package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 核对后发出的指令单。记在这起事件上。
 */
@Data
public class ResponseOrderIssueReqVO {

    @Schema(description = "应急事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "步骤所属级别")
    @NotBlank(message = "请选择级别")
    private String level;

    @Schema(description = "预案上的步骤编号")
    @NotBlank(message = "步骤编号不能为空")
    private String nodeKey;

    @Schema(description = "签发人。可以空着")
    private String issuer;

    @Schema(description = "签发时间")
    @NotBlank(message = "请填写签发时间")
    private String issuedAt;

    @Schema(description = "发令人。从这起事件的指挥机构里选")
    @NotBlank(message = "请选择发令人")
    private String transmitter;

    @Schema(description = "传令时间")
    @NotBlank(message = "请填写传令时间")
    private String transmittedAt;

    @Schema(description = "受理单位。从组织架构里选，可以空着")
    private String receiveOrg;

    @Schema(description = "命令内容")
    @NotBlank(message = "请填写命令内容")
    private String content;

    @Schema(description = "受令单位。从组织架构树上选，可以空着")
    private String receiveUnit;

    @Schema(description = "受令人。可以空着")
    private String receiver;

    @Schema(description = "受令时间。可以空着")
    private String receivedAt;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "填表人。从这起事件的指挥机构里选")
    private String filler;

    @Schema(description = "审核人。从这起事件的指挥机构里选")
    private String reviewer;

    @Schema(description = "审核时间。扫码签署后写下")
    private String reviewedAt;

    @Schema(description = "审核人手写签名")
    private String signature;
}
