package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 在原来的设备上标明或取消救援。
 */
@Data
public class MaterialRescueMarkReqVO {

    @Schema(description = "设备记录编号")
    @NotNull
    private Long recordId;

    @Schema(description = "标明为救援物资")
    @NotNull
    private Boolean marked;
}
