package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 把这起事件在预案流程图上停住的框记下来。不改阶段。
 */
@Data
public class EmergencyCommandMoveFlowReqVO {

    @Schema(description = "事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "流程图上的框")
    @NotBlank(message = "没有指定框")
    private String nodeId;

    @Schema(description = "记到脉络上的字。框上的名称，或这个框里的一条事项")
    @NotBlank(message = "没有要记下的字")
    private String label;
}
