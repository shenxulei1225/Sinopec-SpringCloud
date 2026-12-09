package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 指挥页改选一步的状态。
 * 可以改回未完成、执行中或已完成。写在这起事件的脉络上。
 */
@Data
public class EmergencyCommandSetStepStatusReqVO {

    @Schema(description = "应急事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "步骤所属级别。预警为 warning，后期处置为 aftermath")
    @NotBlank(message = "请选择级别")
    private String level;

    @Schema(description = "预案上的步骤编号")
    @NotBlank(message = "步骤编号不能为空")
    private String nodeKey;

    @Schema(description = "未完成、执行中或已完成")
    @NotBlank(message = "请选择状态")
    private String runStatus;
}
