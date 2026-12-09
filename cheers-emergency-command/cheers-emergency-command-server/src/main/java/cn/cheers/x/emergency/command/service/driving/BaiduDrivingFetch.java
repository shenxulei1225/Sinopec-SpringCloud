package cn.cheers.x.emergency.command.service.driving;

/**
 * 按两个地球坐标向百度取一条驾车路径。
 * 请求按地球坐标发出。返回的点是国测局坐标，由调用方换回地球坐标。
 */
public interface BaiduDrivingFetch {

    AmapDrivingResponseParser.Parsed fetch(String token, double originLongitude, double originLatitude,
            double destinationLongitude, double destinationLatitude);
}
