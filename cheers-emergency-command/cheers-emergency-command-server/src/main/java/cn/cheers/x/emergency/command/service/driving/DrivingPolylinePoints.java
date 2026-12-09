package cn.cheers.x.emergency.command.service.driving;

import java.util.ArrayList;
import java.util.List;

/**
 * 把地图返回的「经度,纬度;经度,纬度」收成折线。
 * 坏点跳过。相邻重复点只留一个。整条线不足两个点时，由调用方说明没有路线。
 */
final class DrivingPolylinePoints {

    private DrivingPolylinePoints() {
    }

    static void append(List<double[]> points, String polyline) {
        for (double[] point : parseRaw(polyline)) {
            if (!points.isEmpty()) {
                double[] last = points.get(points.size() - 1);
                if (last[0] == point[0] && last[1] == point[1]) {
                    continue;
                }
            }
            points.add(point);
        }
    }

    /** 路况按原始坐标个数切，重复点也要留下。整条折线拼接时再去掉相接的重复点。 */
    static List<double[]> parseRaw(String polyline) {
        List<double[]> points = new ArrayList<>();
        if (polyline == null || polyline.isBlank()) {
            return points;
        }
        for (String pair : polyline.split(";")) {
            String[] parts = pair.split(",");
            if (parts.length != 2) {
                continue;
            }
            try {
                double longitude = Double.parseDouble(parts[0]);
                double latitude = Double.parseDouble(parts[1]);
                if (!Double.isFinite(longitude) || !Double.isFinite(latitude)) {
                    continue;
                }
                points.add(new double[] { longitude, latitude });
            } catch (NumberFormatException ex) {
                // 跳过这一对坏点。
            }
        }
        return points;
    }
}
