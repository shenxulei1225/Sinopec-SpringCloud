package cn.cheers.x.module.dynamicbusiness.api.location.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 落在区域内的一条记录。距离只在请求给了圆心时有值。
 */
@Data
public class LocationHitDTO {

    @Schema(description = "目录注册编码")
    private String catalog;

    @Schema(description = "记录编号")
    private Long id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "经度")
    private Double longitude;

    @Schema(description = "纬度")
    private Double latitude;

    @Schema(description = "到圆心的直线距离（公里）。没给圆心时为空")
    private Double distanceKm;
}
