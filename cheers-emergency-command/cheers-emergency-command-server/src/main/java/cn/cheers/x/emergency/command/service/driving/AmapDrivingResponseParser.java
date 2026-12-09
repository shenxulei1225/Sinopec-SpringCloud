package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.framework.common.exception.ServiceException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 把高德驾车接口的正文收成折线、耗时和路况段。
 *
 * 管什么：读 status、第一条路径的米数、秒数，以及每一步的 polyline。有 tmcs 时按每一小段的路况切开。
 * 不管什么：不发请求，不把坐标换回地球坐标。没有路径时直接说明，不另造一条线。
 * 禁止：没有 tmcs 时把整段编成拥堵。那种段是 unknown。
 */
public final class AmapDrivingResponseParser {

    private AmapDrivingResponseParser() {
    }

    public record Parsed(List<double[]> points, long distanceMeters, long durationSeconds,
            List<DrivingTrafficSpans.TrafficSpan> spans) {

        public Parsed(List<double[]> points, long distanceMeters, long durationSeconds) {
            this(points, distanceMeters, durationSeconds, List.of());
        }
    }

    public static Parsed parse(String body) {
        JSONObject root = readObject(body);
        if (!"1".equals(root.getString("status"))) {
            throw new ServiceException(502, explain(root.getString("info")));
        }
        JSONObject route = root.getJSONObject("route");
        JSONArray paths = route == null ? null : route.getJSONArray("paths");
        if (paths == null || paths.isEmpty()) {
            throw new ServiceException(502, "没有规划出驾车路线");
        }
        JSONObject path = paths.getJSONObject(0);
        if (path == null) {
            throw new ServiceException(502, "没有规划出驾车路线");
        }
        List<double[]> points = new ArrayList<>();
        List<DrivingTrafficSpans.TrafficSpan> spans = new ArrayList<>();
        JSONArray steps = path.getJSONArray("steps");
        if (steps != null) {
            for (int index = 0; index < steps.size(); index++) {
                JSONObject step = steps.getJSONObject(index);
                if (step == null) {
                    continue;
                }
                DrivingPolylinePoints.append(points, step.getString("polyline"));
                appendStepTraffic(spans, step);
            }
        }
        if (points.size() < 2) {
            throw new ServiceException(502, "没有规划出驾车路线");
        }
        return new Parsed(
                List.copyOf(points),
                path.getLongValue("distance"),
                path.getLongValue("duration"),
                DrivingTrafficSpans.merge(spans));
    }

    /** 这一步有路况小段就按小段切。没有就整步标成没有路况。 */
    private static void appendStepTraffic(List<DrivingTrafficSpans.TrafficSpan> spans, JSONObject step) {
        int before = spans.size();
        JSONArray tmcs = step.getJSONArray("tmcs");
        if (tmcs != null) {
            for (int index = 0; index < tmcs.size(); index++) {
                JSONObject tmc = tmcs.getJSONObject(index);
                if (tmc == null) {
                    continue;
                }
                DrivingTrafficSpans.addPolyline(
                        spans,
                        DrivingPolylinePoints.parseRaw(tmc.getString("polyline")),
                        DrivingTrafficSpans.fromAmap(tmc.getString("status")));
            }
        }
        if (spans.size() == before) {
            DrivingTrafficSpans.addPolyline(
                    spans,
                    DrivingPolylinePoints.parseRaw(step.getString("polyline")),
                    DrivingTrafficSpans.UNKNOWN);
        }
    }

    private static JSONObject readObject(String body) {
        try {
            JSONObject root = JSON.parseObject(body);
            if (root == null) {
                throw new ServiceException(502, "驾车路线返回的内容无法识别");
            }
            return root;
        } catch (ServiceException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ServiceException(502, "驾车路线返回的内容无法识别");
        }
    }

    private static String explain(String info) {
        if (info == null) {
            return "没有规划出驾车路线";
        }
        return switch (info) {
            case "INVALID_USER_KEY", "INVALID_USER_SCODE" -> "驾车路线服务密钥无效";
            case "USERKEY_PLAT_NOMATCH" -> "高德这把密钥不是 Web 服务密钥";
            case "DAILY_QUERY_OVER_LIMIT", "ACCESS_TOO_FREQUENT" -> "驾车路线服务今日额度已用完";
            default -> "没有规划出驾车路线";
        };
    }
}
