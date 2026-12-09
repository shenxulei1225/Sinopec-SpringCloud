package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 物资管理清单上的一行。来源仍是原来的设备或站内应急资源。
 */
@Data
public class MaterialLedgerRowRespVO {

    @Schema(description = "原记录编号")
    private Long recordId;

    @Schema(description = "来自设备还是站内应急资源")
    private String source;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "设备固定是 1。站内应急资源是可用数量")
    private Integer quantity;

    @Schema(description = "设备是否标明救援。应急物资不用这个标明")
    private Boolean rescueMarked;

    @Schema(description = "这台设备是否已经出库")
    private Boolean outbound;
}
