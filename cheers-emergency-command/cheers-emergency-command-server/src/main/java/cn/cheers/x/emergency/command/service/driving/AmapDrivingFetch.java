package cn.cheers.x.emergency.command.service.driving;

/**
 * 按两个国测局坐标向高德取一条驾车路径。
 * 调用前坐标已经换成高德使用的坐标。返回的点仍是国测局坐标。
 */
public interface AmapDrivingFetch {

    AmapDrivingResponseParser.Parsed fetchGcj(String token, double originLongitude, double originLatitude,
            double destinationLongitude, double destinationLatitude);
}
