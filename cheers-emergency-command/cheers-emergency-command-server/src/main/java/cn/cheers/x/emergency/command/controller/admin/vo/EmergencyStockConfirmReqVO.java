package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EmergencyStockConfirmReqVO {

    @Schema(description = "应急事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "步骤所属级别")
    @NotBlank(message = "请选择级别")
    private String level;

    @Schema(description = "挂了出入库的响应步骤编号")
    @NotBlank(message = "步骤编号不能为空")
    private String nodeKey;

    @Schema(description = "待装车的出库单编号")
    @NotBlank(message = "请选择出库单")
    private String recordId;

    @Schema(description = "现场扫到的标签")
    @NotBlank(message = "请填写标签")
    private String tagCode;
}
