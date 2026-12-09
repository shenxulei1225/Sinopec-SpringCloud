package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 接报选中的管线段或场站读出的所属单位。
 * 两边一致时带上单位编号和名称。不一致或没读到时只给说明，不挑一边。
 */
@Data
public class EmergencyOwningUnitRespVO {

    @Schema(description = "所属单位编号。两边不一致或没读到时为空")
    private String unitId;

    @Schema(description = "所属单位名称。两边不一致或没读到时为空")
    private String unitName;

    @Schema(description = "给接报和指挥页看的一句")
    private String note;
}
