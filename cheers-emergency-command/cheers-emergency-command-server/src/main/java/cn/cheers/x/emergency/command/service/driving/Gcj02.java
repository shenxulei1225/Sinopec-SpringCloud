package cn.cheers.x.emergency.command.service.driving;

/**
 * 地球坐标（WGS84）和高德使用的国测局坐标（GCJ-02）互转。
 *
 * 管什么：指挥场景上的点是地球坐标。发给高德之前要换成国测局坐标，返回的折线再换回来，线才贴在卫星图的道路上。
 * 不管什么：不判断这条路走不走得通。中国境外两种坐标相同。
 */
public final class Gcj02 {

    private static final double EARTH_A = 6378245.0;
    private static final double EARTH_EE = 0.00669342162296594323;

    private Gcj02() {
    }

    public static double[] wgs84ToGcj02(double longitude, double latitude) {
        if (outsideChina(longitude, latitude)) {
            return new double[] { longitude, latitude };
        }
        double[] offset = offset(longitude, latitude);
        return new double[] { longitude + offset[0], latitude + offset[1] };
    }

    /** 迭代两轮，把高德折线收回地球坐标。偏差留在米级，够贴到道路上。 */
    public static double[] gcj02ToWgs84(double longitude, double latitude) {
        if (outsideChina(longitude, latitude)) {
            return new double[] { longitude, latitude };
        }
        double wgsLongitude = longitude;
        double wgsLatitude = latitude;
        for (int round = 0; round < 2; round++) {
            double[] gcj = wgs84ToGcj02(wgsLongitude, wgsLatitude);
            wgsLongitude += longitude - gcj[0];
            wgsLatitude += latitude - gcj[1];
        }
        return new double[] { wgsLongitude, wgsLatitude };
    }

    private static boolean outsideChina(double longitude, double latitude) {
        return longitude < 72.004 || longitude > 137.8347 || latitude < 0.8293 || latitude > 55.8271;
    }

    private static double[] offset(double longitude, double latitude) {
        double deltaLatitude = transformLatitude(longitude - 105.0, latitude - 35.0);
        double deltaLongitude = transformLongitude(longitude - 105.0, latitude - 35.0);
        double radian = latitude / 180.0 * Math.PI;
        double magic = Math.sin(radian);
        magic = 1 - EARTH_EE * magic * magic;
        double sqrtMagic = Math.sqrt(magic);
        deltaLatitude = (deltaLatitude * 180.0) / ((EARTH_A * (1 - EARTH_EE)) / (magic * sqrtMagic) * Math.PI);
        deltaLongitude = (deltaLongitude * 180.0) / (EARTH_A / sqrtMagic * Math.cos(radian) * Math.PI);
        return new double[] { deltaLongitude, deltaLatitude };
    }

    private static double transformLatitude(double x, double y) {
        double value = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x));
        value += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0;
        value += (20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin(y / 3.0 * Math.PI)) * 2.0 / 3.0;
        value += (160.0 * Math.sin(y / 12.0 * Math.PI) + 320 * Math.sin(y * Math.PI / 30.0)) * 2.0 / 3.0;
        return value;
    }

    private static double transformLongitude(double x, double y) {
        double value = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x));
        value += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0;
        value += (20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin(x / 3.0 * Math.PI)) * 2.0 / 3.0;
        value += (150.0 * Math.sin(x / 12.0 * Math.PI) + 300.0 * Math.sin(x / 30.0 * Math.PI)) * 2.0 / 3.0;
        return value;
    }
}
