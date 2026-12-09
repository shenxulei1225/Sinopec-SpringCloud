package cn.cheers.x.emergency.command.service.driving;

import java.util.ArrayList;
import java.util.List;

/**
 * 把一条驾车折线按返回的路况切成几段。
 *
 * 管什么：畅通、缓行、拥堵、严重拥堵，以及没有路况。相邻且路况相同的段合成一段。
 * 不管什么：不请求地图。不按时速另算分钟。
 * 禁止：接口没给路况时编成拥堵。那种段用 unknown，地图上仍画原来的蓝线。
 */
final class DrivingTrafficSpans {

    static final String UNKNOWN = "unknown";
    static final String SMOOTH = "smooth";
    static final String SLOW = "slow";
    static final String CONGESTED = "congested";
    static final String SEVERE = "severe";

    record TrafficSpan(List<double[]> points, String traffic) {
    }

    record Part(int count, String traffic) {
    }

    private DrivingTrafficSpans() {
    }

    /** 百度一步里的 status。0 和认不出的值都是没有路况。 */
    static String fromBaidu(int status) {
        return switch (status) {
            case 1 -> SMOOTH;
            case 2 -> SLOW;
            case 3 -> CONGESTED;
            case 4 -> SEVERE;
            default -> UNKNOWN;
        };
    }

    /** 高德一小段的中文路况。认不出就不当成拥堵。 */
    static String fromAmap(String status) {
        if (status == null) {
            return UNKNOWN;
        }
        return switch (status) {
            case "畅通" -> SMOOTH;
            case "缓行" -> SLOW;
            case "拥堵" -> CONGESTED;
            case "严重拥堵" -> SEVERE;
            default -> UNKNOWN;
        };
    }

    /**
     * 按 path 里的坐标个数切。geo_cnt 从当前点起，数的是原始坐标，含重复点。
     * 下一段带上上一段的末点，颜色才接得上。没有分段说明时，整步都是没有路况。
     */
    static List<TrafficSpan> split(List<double[]> raw, List<Part> parts) {
        if (raw.size() < 2) {
            return List.of();
        }
        if (parts.isEmpty()) {
            return List.of(span(raw, UNKNOWN));
        }
        List<TrafficSpan> spans = new ArrayList<>();
        int cursor = 0;
        for (Part part : parts) {
            if (part.count <= 0 || cursor >= raw.size()) {
                continue;
            }
            int end = Math.min(raw.size(), cursor + part.count);
            List<double[]> slice = new ArrayList<>(raw.subList(cursor, end));
            if (cursor > 0) {
                double[] joint = raw.get(cursor - 1);
                double[] first = slice.get(0);
                if (first[0] != joint[0] || first[1] != joint[1]) {
                    slice.add(0, joint);
                }
            }
            addIfDrawable(spans, slice, part.traffic);
            cursor = end;
        }
        if (cursor < raw.size()) {
            List<double[]> rest = new ArrayList<>(raw.subList(cursor, raw.size()));
            double[] joint = raw.get(cursor - 1);
            rest.add(0, joint);
            addIfDrawable(spans, rest, UNKNOWN);
        }
        return merge(spans);
    }

    /** 高德每一小段自带折线。接不上上一段时补上末点。 */
    static void addPolyline(List<TrafficSpan> spans, List<double[]> raw, String traffic) {
        if (raw.size() < 2) {
            return;
        }
        List<double[]> slice = new ArrayList<>(raw);
        if (!spans.isEmpty()) {
            List<double[]> previous = spans.get(spans.size() - 1).points();
            double[] joint = previous.get(previous.size() - 1);
            double[] first = slice.get(0);
            if (first[0] != joint[0] || first[1] != joint[1]) {
                slice.add(0, joint);
            }
        }
        addIfDrawable(spans, slice, traffic);
    }

    static List<TrafficSpan> merge(List<TrafficSpan> spans) {
        List<TrafficSpan> merged = new ArrayList<>();
        for (TrafficSpan span : spans) {
            if (span.points().size() < 2) {
                continue;
            }
            if (merged.isEmpty() || !merged.get(merged.size() - 1).traffic().equals(span.traffic())) {
                merged.add(span);
                continue;
            }
            List<double[]> joined = new ArrayList<>(merged.get(merged.size() - 1).points());
            for (double[] point : span.points()) {
                double[] last = joined.get(joined.size() - 1);
                if (last[0] != point[0] || last[1] != point[1]) {
                    joined.add(point);
                }
            }
            merged.set(merged.size() - 1, new TrafficSpan(List.copyOf(joined), span.traffic()));
        }
        return List.copyOf(merged);
    }

    private static void addIfDrawable(List<TrafficSpan> spans, List<double[]> slice, String traffic) {
        List<double[]> points = dedupe(slice);
        if (points.size() >= 2) {
            spans.add(new TrafficSpan(points, traffic));
        }
    }

    private static TrafficSpan span(List<double[]> raw, String traffic) {
        return new TrafficSpan(dedupe(raw), traffic);
    }

    private static List<double[]> dedupe(List<double[]> raw) {
        List<double[]> points = new ArrayList<>();
        for (double[] point : raw) {
            if (!points.isEmpty()) {
                double[] last = points.get(points.size() - 1);
                if (last[0] == point[0] && last[1] == point[1]) {
                    continue;
                }
            }
            points.add(point);
        }
        return List.copyOf(points);
    }
}
