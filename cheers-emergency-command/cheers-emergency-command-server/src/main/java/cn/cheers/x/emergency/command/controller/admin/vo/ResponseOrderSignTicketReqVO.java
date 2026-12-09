package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 指挥页选定审核人后，请系统给这一位出一张签署码。
 */
@Data
public class ResponseOrderSignTicketReqVO {

    @Schema(description = "应急事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "步骤所属级别")
    @NotBlank(message = "请选择级别")
    private String level;

    @Schema(description = "预案上的步骤编号")
    @NotBlank(message = "步骤编号不能为空")
    private String nodeKey;

    @Schema(description = "审核人。从这起事件的指挥机构里选")
    @NotBlank(message = "请先选择审核人")
    private String reviewer;
}
