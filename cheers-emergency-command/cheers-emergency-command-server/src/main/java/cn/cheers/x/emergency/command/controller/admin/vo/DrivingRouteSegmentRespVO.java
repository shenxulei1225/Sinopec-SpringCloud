package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 驾车路线上路况相同的一段。点已经换回地球坐标。
 * traffic：unknown 没有路况，smooth 畅通，slow 缓行，congested 拥堵，severe 严重拥堵。
 */
@Data
public class DrivingRouteSegmentRespVO {

    @Schema(description = "这一段的折线，按行进顺序")
    private List<DrivingRoutePointRespVO> points;

    @Schema(description = "这一段的路况。没有路况时是 unknown")
    private String traffic;
}
