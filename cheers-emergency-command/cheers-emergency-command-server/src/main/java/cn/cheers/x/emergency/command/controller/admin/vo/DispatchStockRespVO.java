package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 这一次调拨要读的需求和存放点。需求来自处置方案。存放点来自已标明的设备和站内应急资源。
 */
@Data
public class DispatchStockRespVO {

    @Schema(description = "处置方案上的物资行。还没有逐行时为空")
    private List<Demand> demands = new ArrayList<>();

    @Schema(description = "方案还没有逐行物资时的说明。有逐行时为空")
    private String demandNote;

    @Schema(description = "能调拨的存放点")
    private List<DispatchStockPointRespVO> points = new ArrayList<>();

    /** 处置方案上的一行。 */
    @Data
    public static class Demand {
        private String materialCode;
        private String materialName;
        private Integer requiredQuantity;
        private Integer wantedMinutes;
    }
}
