package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * 向百度要一条驾车路线。
 *
 * 管什么：带上 GIS 管理里保存的百度密钥。起点和终点按地球坐标提交，要求返回国测局坐标的折线。
 * 不管什么：不保存密钥。不把直线当成路线。
 * 禁止：把密钥写进日志或返回给页面。百度的参数是「纬度,经度」，和经度在前的地图不一样。
 */
@Service
public class BaiduDrivingRouteClient implements BaiduDrivingFetch {

    private static final String DRIVING_URL = "https://api.map.baidu.com/direction/v2/driving";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);

    private final HttpClient http;

    public BaiduDrivingRouteClient() {
        this(HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
    }

    BaiduDrivingRouteClient(HttpClient http) {
        this.http = http;
    }

    @Override
    public AmapDrivingResponseParser.Parsed fetch(String token, double originLongitude, double originLatitude,
            double destinationLongitude, double destinationLatitude) {
        String key = token == null ? "" : token.trim();
        if (!StringUtils.hasText(key)) {
            throw new ServiceException(400, "还没有配置驾车路线服务");
        }
        URI uri = URI.create(DRIVING_URL + "?" + query(
                originLongitude, originLatitude, destinationLongitude, destinationLatitude, key));
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(REQUEST_TIMEOUT).GET().build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new ServiceException(502, "驾车路线暂时没有响应");
            }
            return BaiduDrivingResponseParser.parse(response.body());
        } catch (ServiceException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ServiceException(502, "驾车路线暂时没有响应");
        } catch (Exception ex) {
            throw new ServiceException(502, "驾车路线暂时没有响应");
        }
    }

    /** 百度要求纬度在前。coord_type=wgs84 表示传入的是地球坐标。ret_coordtype=gcj02 表示折线按国测局坐标返回。 */
    private static String query(double originLongitude, double originLatitude,
            double destinationLongitude, double destinationLatitude, String key) {
        return "origin=" + pair(originLatitude, originLongitude)
                + "&destination=" + pair(destinationLatitude, destinationLongitude)
                + "&coord_type=wgs84&ret_coordtype=gcj02&ak="
                + URLEncoder.encode(key, StandardCharsets.UTF_8);
    }

    private static String pair(double first, double second) {
        return String.format(Locale.US, "%.6f,%.6f", first, second);
    }
}
