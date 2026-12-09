package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.framework.common.exception.ServiceException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 把百度驾车接口的正文收成折线、耗时和路况段。
 *
 * 管什么：读 status、第一条路线的米数、秒数，以及每一步的 path。一步里若有 traffic_condition，按坐标个数切开。
 * 不管什么：不发请求，不把坐标换回地球坐标。没有路径时直接说明，不另造一条线。
 * 禁止：没有路况时把这一步编成拥堵。那种段是 unknown。
 */
public final class BaiduDrivingResponseParser {

    private BaiduDrivingResponseParser() {
    }

    public static AmapDrivingResponseParser.Parsed parse(String body) {
        JSONObject root = readObject(body);
        int status = root.getIntValue("status");
        if (status != 0) {
            throw new ServiceException(502, explain(status));
        }
        JSONObject result = root.getJSONObject("result");
        JSONArray routes = result == null ? null : result.getJSONArray("routes");
        if (routes == null || routes.isEmpty()) {
            throw new ServiceException(502, "没有规划出驾车路线");
        }
        JSONObject route = routes.getJSONObject(0);
        if (route == null) {
            throw new ServiceException(502, "没有规划出驾车路线");
        }
        List<double[]> points = new ArrayList<>();
        List<DrivingTrafficSpans.TrafficSpan> spans = new ArrayList<>();
        JSONArray steps = route.getJSONArray("steps");
        if (steps != null) {
            for (int index = 0; index < steps.size(); index++) {
                JSONObject step = steps.getJSONObject(index);
                if (step == null) {
                    continue;
                }
                String path = step.getString("path");
                DrivingPolylinePoints.append(points, path);
                spans.addAll(DrivingTrafficSpans.split(
                        DrivingPolylinePoints.parseRaw(path),
                        baiduParts(step.getJSONArray("traffic_condition"))));
            }
        }
        if (points.size() < 2) {
            throw new ServiceException(502, "没有规划出驾车路线");
        }
        return new AmapDrivingResponseParser.Parsed(
                List.copyOf(points),
                route.getLongValue("distance"),
                route.getLongValue("duration"),
                DrivingTrafficSpans.merge(spans));
    }

    /** 百度用 status 和 geo_cnt。缺了这一段说明，就交给切段逻辑整步标成没有路况。 */
    private static List<DrivingTrafficSpans.Part> baiduParts(JSONArray conditions) {
        if (conditions == null || conditions.isEmpty()) {
            return List.of();
        }
        List<DrivingTrafficSpans.Part> parts = new ArrayList<>();
        for (int index = 0; index < conditions.size(); index++) {
            JSONObject condition = conditions.getJSONObject(index);
            if (condition == null) {
                continue;
            }
            parts.add(new DrivingTrafficSpans.Part(
                    condition.getIntValue("geo_cnt"),
                    DrivingTrafficSpans.fromBaidu(condition.getIntValue("status"))));
        }
        return parts;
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

    /** 密钥、额度、未开通要分开说。其余非 0 状态才是「没有规划出路线」。 */
    private static String explain(int status) {
        return switch (status) {
            case 2 -> "驾车路线的起终点无法识别";
            case 3, 5, 101, 200, 201, 202 -> "驾车路线服务密钥无效";
            case 4, 301, 302 -> "驾车路线服务今日额度已用完";
            case 210 -> "百度这把密钥限制了调用地址";
            case 220 -> "百度这把密钥是浏览器端的，不能用来算驾车路线";
            case 240, 260, 261 -> "百度这把密钥没有开通驾车路线服务";
            default -> "没有规划出驾车路线";
        };
    }
}
