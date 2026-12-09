package cn.cheers.x.module.dynamicbusiness.service.location;

/**
 * 区域判断和直线距离。
 *
 * 管什么：一个点在不在圆里、在不在画面里，以及到圆心有多远。
 * 不管什么：记录从哪来、谁能看见。
 */
final class LocationGeometry {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private LocationGeometry() {
    }

    /** 球面直线距离（公里），保留两位小数。同一点是 0。 */
    static double straightLineKm(double lng1, double lat1, double lng2, double lat2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double km = 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
        return Math.round(km * 100) / 100.0;
    }

    static boolean insideBounds(double lng, double lat, double west, double south, double east, double north) {
        return lng >= west && lng <= east && lat >= south && lat <= north;
    }
}
