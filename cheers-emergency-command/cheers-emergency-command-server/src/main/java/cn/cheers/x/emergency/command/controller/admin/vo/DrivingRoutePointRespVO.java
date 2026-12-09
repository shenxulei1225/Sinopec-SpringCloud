package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 驾车路线上的一个点。已经换回地球坐标，可以直接画到三维场景。
 */
@Data
public class DrivingRoutePointRespVO {

    @Schema(description = "经度，地球坐标")
    private Double longitude;

    @Schema(description = "纬度，地球坐标")
    private Double latitude;
}
