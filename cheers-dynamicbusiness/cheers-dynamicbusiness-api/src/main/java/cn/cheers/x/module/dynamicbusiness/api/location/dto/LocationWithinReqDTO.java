package cn.cheers.x.module.dynamicbusiness.api.location.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 按区域列出记录的请求。
 *
 * 区域是圆心，或地图画面的西、南、东、北。两种可以同时给。
 */
@Data
public class LocationWithinReqDTO {

    @Schema(description = "要查的目录注册编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请选择要查的目录")
    private List<String> catalogs;

    @Schema(description = "坐标字段。空着读 coordinate_gis")
    private String coordinateField;

    @Schema(description = "圆心经度。和纬度一起给")
    private Double centerLongitude;

    @Schema(description = "圆心纬度。和经度一起给")
    private Double centerLatitude;

    @Schema(description = "半径（公里）。空着表示不限半径，仍要有圆心才按距离排序")
    private Double radiusKm;

    @Schema(description = "画面西边经度")
    private Double west;

    @Schema(description = "画面南边纬度")
    private Double south;

    @Schema(description = "画面东边经度")
    private Double east;

    @Schema(description = "画面北边纬度")
    private Double north;
}
