package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EmergencyStockSlipRespVO {

    @Schema(description = "这一张出库单的编号")
    private String recordId;

    @Schema(description = "步骤所属级别")
    private String level;

    @Schema(description = "挂了出入库的步骤编号")
    private String nodeKey;

    @Schema(description = "站内应急资源编号")
    private String resourceId;

    @Schema(description = "出库数量")
    private String quantity;

    @Schema(description = "出库时写下的标签")
    private String tagCode;

    @Schema(description = "待装车或已装车确认")
    private String status;
}
