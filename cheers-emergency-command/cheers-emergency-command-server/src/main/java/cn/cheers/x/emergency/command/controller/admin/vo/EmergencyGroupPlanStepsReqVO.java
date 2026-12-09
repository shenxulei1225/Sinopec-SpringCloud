package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EmergencyGroupPlanStepsReqVO {

    @Schema(description = "应急预案编号")
    @NotBlank(message = "预案编号不能为空")
    private String planId;

    @Schema(description = "集团步骤正文。只替换响应步骤，不包含本地挂载")
    @NotNull(message = "步骤正文不能为空")
    private Object stepTree;

    @Schema(description = "集团预警步骤。不传则不改预警步骤")
    private Object warningSteps;
}
