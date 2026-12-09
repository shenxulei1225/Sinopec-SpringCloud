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
 * 向高德要一条驾车路线。
 *
 * 管什么：带上 GIS 管理里保存的高德密钥，请求速度优先的驾车路径，并要每一小段路况，把正文交给解析。
 * 不管什么：不保存密钥。密钥由调用方传入。不把直线当成路线。
 * 禁止：把密钥写进日志或返回给页面。
 */
@Service
public class AmapDrivingRouteClient implements AmapDrivingFetch {

    private static final String DRIVING_URL = "https://restapi.amap.com/v3/direction/driving";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);

    private final HttpClient http;

    public AmapDrivingRouteClient() {
        this(HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
    }

    AmapDrivingRouteClient(HttpClient http) {
        this.http = http;
    }

    @Override
    public AmapDrivingResponseParser.Parsed fetchGcj(String token, double originLongitude, double originLatitude,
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
            return AmapDrivingResponseParser.parse(response.body());
        } catch (ServiceException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ServiceException(502, "驾车路线暂时没有响应");
        } catch (Exception ex) {
            throw new ServiceException(502, "驾车路线暂时没有响应");
        }
    }

    private static String query(double originLongitude, double originLatitude,
            double destinationLongitude, double destinationLatitude, String key) {
        return "origin=" + pair(originLongitude, originLatitude)
                + "&destination=" + pair(destinationLongitude, destinationLatitude)
                + "&extensions=all&strategy=0&output=JSON&key="
                + URLEncoder.encode(key, StandardCharsets.UTF_8);
    }

    private static String pair(double longitude, double latitude) {
        return String.format(Locale.US, "%.6f,%.6f", longitude, latitude);
    }
}
