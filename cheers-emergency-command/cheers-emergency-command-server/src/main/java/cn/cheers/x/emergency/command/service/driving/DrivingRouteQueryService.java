package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.emergency.command.controller.admin.vo.DrivingRoutePointRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.DrivingRouteRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.DrivingRouteSegmentRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 事件位置到一处资源的驾车路线。
 *
 * 管什么：校验两个地球坐标，按 GIS 管理里已保存的密钥向百度或高德取路，再把折线和路况段换回地球坐标。
 * 已保存百度就用百度。只保存了高德才用高德。三十秒内同一对起终点直接用上次的结果。
 * 路况只保留接口返回的段。没有路况的段标 unknown，不编成拥堵。耗时仍用返回的秒数。
 * 不管什么：不筛 5、10、30 公里名单。那份名单仍按直线距离。不在站场路网上算最短路。不写任何目录。不保存密钥。
 * 禁止：没有返回路线时，用直线和固定时速填一条看起来能走的线。
 */
@Service
public class DrivingRouteQueryService {

    private static final long CACHE_MILLIS = 30 * 1000L;
    private static final int CACHE_LIMIT = 500;
    /** 两点已经几乎重合时，人就在这个位置，不必再请求。大约十几米。 */
    private static final double SAME_PLACE_DEGREES = 0.00015;
    private static final String BAIDU = "baidu";
    private static final String AMAP = "amap";

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    @Resource
    private DrivingMapCredentialSource credentials;
    @Resource
    private AmapDrivingFetch amap;
    @Resource
    private BaiduDrivingFetch baidu;

    /**
     * @param originLongitude 出发经度，地球坐标。事件中心点
     * @param originLatitude 出发纬度
     * @param destinationLongitude 到达经度。勾选的那一件资源
     * @param destinationLatitude 到达纬度
     * @return 沿路折线、米数、秒数、路况段。坐标已是地球坐标
     */
    public DrivingRouteRespVO plan(Double originLongitude, Double originLatitude,
            Double destinationLongitude, Double destinationLatitude) {
        requireCoordinate(originLongitude, originLatitude);
        requireCoordinate(destinationLongitude, destinationLatitude);
        if (samePlace(originLongitude, originLatitude, destinationLongitude, destinationLatitude)) {
            return route(List.of(point(originLongitude, originLatitude)), 0L, 0L, List.of());
        }
        DrivingMapCredential credential = currentCredential();
        String key = cacheKey(credential.providerCode(), originLongitude, originLatitude,
                destinationLongitude, destinationLatitude);
        CacheEntry cached = cache.get(key);
        long now = System.currentTimeMillis();
        if (cached != null && cached.expiresAt > now) {
            return cached.route;
        }
        AmapDrivingResponseParser.Parsed parsed = fetch(credential, originLongitude, originLatitude,
                destinationLongitude, destinationLatitude);
        List<DrivingRoutePointRespVO> points = toEarth(parsed.points());
        if (points.size() < 2) {
            throw new ServiceException(502, "没有规划出驾车路线");
        }
        List<DrivingRouteSegmentRespVO> segments = new ArrayList<>();
        for (DrivingTrafficSpans.TrafficSpan span : parsed.spans()) {
            List<DrivingRoutePointRespVO> spanPoints = toEarth(span.points());
            if (spanPoints.size() < 2) {
                continue;
            }
            DrivingRouteSegmentRespVO segment = new DrivingRouteSegmentRespVO();
            segment.setPoints(spanPoints);
            segment.setTraffic(span.traffic());
            segments.add(segment);
        }
        if (segments.isEmpty()) {
            DrivingRouteSegmentRespVO whole = new DrivingRouteSegmentRespVO();
            whole.setPoints(points);
            whole.setTraffic(DrivingTrafficSpans.UNKNOWN);
            segments.add(whole);
        }
        DrivingRouteRespVO result = route(points, parsed.distanceMeters(), parsed.durationSeconds(), segments);
        if (cache.size() >= CACHE_LIMIT) {
            cache.clear();
        }
        cache.put(key, new CacheEntry(result, now + CACHE_MILLIS));
        return result;
    }

    /** 测试换上 GIS 管理里的那一把密钥。 */
    void useCredentials(DrivingMapCredentialSource credentials) {
        this.credentials = credentials;
    }

    /** 测试换上一个不访问网络的高德实现。 */
    void useAmap(AmapDrivingFetch amap) {
        this.amap = amap;
    }

    /** 测试换上一个不访问网络的百度实现。 */
    void useBaidu(BaiduDrivingFetch baidu) {
        this.baidu = baidu;
    }

    private DrivingMapCredential currentCredential() {
        DrivingMapCredential credential = credentials == null ? null : credentials.current();
        if (credential == null || !StringUtils.hasText(credential.token())
                || (!BAIDU.equals(credential.providerCode()) && !AMAP.equals(credential.providerCode()))) {
            throw new ServiceException(400, "还没有配置驾车路线服务");
        }
        return credential;
    }

    private AmapDrivingResponseParser.Parsed fetch(DrivingMapCredential credential, double originLongitude,
            double originLatitude, double destinationLongitude, double destinationLatitude) {
        if (BAIDU.equals(credential.providerCode())) {
            return baidu.fetch(credential.token(), originLongitude, originLatitude,
                    destinationLongitude, destinationLatitude);
        }
        double[] origin = Gcj02.wgs84ToGcj02(originLongitude, originLatitude);
        double[] destination = Gcj02.wgs84ToGcj02(destinationLongitude, destinationLatitude);
        return amap.fetchGcj(credential.token(), origin[0], origin[1], destination[0], destination[1]);
    }

    private static List<DrivingRoutePointRespVO> toEarth(List<double[]> gcjPoints) {
        List<DrivingRoutePointRespVO> points = new ArrayList<>();
        for (double[] gcj : gcjPoints) {
            double[] wgs = Gcj02.gcj02ToWgs84(gcj[0], gcj[1]);
            points.add(point(wgs[0], wgs[1]));
        }
        return points;
    }

    private static DrivingRouteRespVO route(List<DrivingRoutePointRespVO> points, long distanceMeters,
            long durationSeconds, List<DrivingRouteSegmentRespVO> segments) {
        DrivingRouteRespVO result = new DrivingRouteRespVO();
        result.setPoints(List.copyOf(points));
        result.setDistanceMeters(distanceMeters);
        result.setDurationSeconds(durationSeconds);
        result.setSegments(List.copyOf(segments));
        return result;
    }

    private static DrivingRoutePointRespVO point(double longitude, double latitude) {
        DrivingRoutePointRespVO point = new DrivingRoutePointRespVO();
        point.setLongitude(longitude);
        point.setLatitude(latitude);
        return point;
    }

    private static void requireCoordinate(Double longitude, Double latitude) {
        if (longitude == null || latitude == null
                || !Double.isFinite(longitude) || !Double.isFinite(latitude)
                || longitude < -180 || longitude > 180 || latitude < -90 || latitude > 90) {
            throw new ServiceException(400, "请给出出发位置和到达位置");
        }
    }

    private static boolean samePlace(double originLongitude, double originLatitude,
            double destinationLongitude, double destinationLatitude) {
        return Math.abs(originLongitude - destinationLongitude) < SAME_PLACE_DEGREES
                && Math.abs(originLatitude - destinationLatitude) < SAME_PLACE_DEGREES;
    }

    private static String cacheKey(String providerCode, double originLongitude, double originLatitude,
            double destinationLongitude, double destinationLatitude) {
        return providerCode + ":traffic:" + String.format(Locale.US, "%.5f,%.5f->%.5f,%.5f",
                originLongitude, originLatitude, destinationLongitude, destinationLatitude);
    }

    private record CacheEntry(DrivingRouteRespVO route, long expiresAt) {
    }
}
