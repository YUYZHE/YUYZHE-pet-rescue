package com.yu.petrescue.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 经纬度距离计算工具。
 */
public final class GeoDistanceUtil {

    private static final double EARTH_RADIUS_KM = 6371.0088D;

    private GeoDistanceUtil() {
    }

    public static boolean hasCoordinate(BigDecimal latitude, BigDecimal longitude) {
        return latitude != null && longitude != null;
    }

    public static BigDecimal distanceKm(BigDecimal fromLatitude,
                                        BigDecimal fromLongitude,
                                        BigDecimal toLatitude,
                                        BigDecimal toLongitude) {
        if (!hasCoordinate(fromLatitude, fromLongitude) || !hasCoordinate(toLatitude, toLongitude)) {
            return null;
        }
        double lat1 = Math.toRadians(fromLatitude.doubleValue());
        double lat2 = Math.toRadians(toLatitude.doubleValue());
        double deltaLat = Math.toRadians(toLatitude.subtract(fromLatitude).doubleValue());
        double deltaLng = Math.toRadians(toLongitude.subtract(fromLongitude).doubleValue());

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return BigDecimal.valueOf(EARTH_RADIUS_KM * c).setScale(2, RoundingMode.HALF_UP);
    }
}
