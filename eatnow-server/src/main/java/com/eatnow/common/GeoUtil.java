package com.eatnow.common;

import java.math.BigDecimal;

/** 地理工具：Haversine 球面距离 */
public final class GeoUtil {

    /** 地球平均半径（公里） */
    private static final double EARTH_RADIUS_KM = 6371.0;

    private GeoUtil() {
    }

    /** 两点球面距离（公里），参数为十进制度 */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    /** BigDecimal 版本；任一坐标为空返回 null */
    public static Double distanceKm(BigDecimal lat1, BigDecimal lng1, BigDecimal lat2, BigDecimal lng2) {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) {
            return null;
        }
        return distanceKm(lat1.doubleValue(), lng1.doubleValue(), lat2.doubleValue(), lng2.doubleValue());
    }

    /** 保留 1 位小数 */
    public static Double round1(Double km) {
        if (km == null) return null;
        return Math.round(km * 10) / 10.0;
    }
}
