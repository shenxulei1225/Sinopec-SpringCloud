package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 改站内应急资源原来那条上的可用数量。
 */
@Data
public class MaterialAvailableReqVO {

    @Schema(description = "站内应急资源记录编号")
    @NotNull
    private Long recordId;

    @Schema(description = "可用数量。不能为负")
    @NotNull
    private Integer quantity;
}
