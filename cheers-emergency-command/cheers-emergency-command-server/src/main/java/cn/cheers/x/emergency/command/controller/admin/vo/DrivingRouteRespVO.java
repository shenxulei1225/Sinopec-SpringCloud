package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 一次驾车路线。只给这一次展示，不写入资源目录。
 */
@Data
public class DrivingRouteRespVO {

    @Schema(description = "沿路折线，按行进顺序。地球坐标")
    private List<DrivingRoutePointRespVO> points;

    @Schema(description = "这条路的米数")
    private Long distanceMeters;

    @Schema(description = "这条路的秒数")
    private Long durationSeconds;

    @Schema(description = "按路况切开的段。没有路况的段 traffic 为 unknown")
    private List<DrivingRouteSegmentRespVO> segments;
}
