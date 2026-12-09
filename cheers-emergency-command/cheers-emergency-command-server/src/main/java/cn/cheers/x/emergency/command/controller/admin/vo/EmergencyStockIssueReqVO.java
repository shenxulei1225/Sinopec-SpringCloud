package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EmergencyStockIssueReqVO {

    @Schema(description = "应急事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "步骤所属级别")
    @NotBlank(message = "请选择级别")
    private String level;

    @Schema(description = "挂了出入库的响应步骤编号")
    @NotBlank(message = "步骤编号不能为空")
    private String nodeKey;

    @Schema(description = "站内应急资源编号")
    @NotBlank(message = "请选择资源")
    private String resourceId;

    @Schema(description = "出库数量")
    @NotBlank(message = "请填写数量")
    private String quantity;

    @Schema(description = "这件物资上的标签")
    @NotBlank(message = "请填写标签")
    private String tagCode;
}
