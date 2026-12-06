package com.recaring.safezone.vo;

import com.recaring.safezone.dataaccess.entity.SafeZone;

import java.time.LocalDateTime;

public record SafeZoneInfo(
        String safeZoneKey,
        String name,
        String address,
        double latitude,
        double longitude,
        int radiusMeters,
        SafeZoneType type,
        LocalDateTime updatedAt
) {
    private static final double EARTH_RADIUS_METERS = 6_371_008.8;

    public static SafeZoneInfo from(SafeZone entity) {
        return new SafeZoneInfo(
                entity.getSafeZoneKey(),
                entity.getName(),
                entity.getAddress(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getRadiusMeters(),
                entity.getType(),
                entity.getUpdatedAt()
        );
    }

    public String version() {
        return String.valueOf(updatedAt);
    }

    public boolean contains(double targetLatitude, double targetLongitude) {
        return distanceMetersTo(targetLatitude, targetLongitude) <= radiusMeters;
    }

    public boolean isClearlyInside(double targetLatitude, double targetLongitude, double marginMeters) {
        double entryRadius = Math.max(radiusMeters - marginMeters, radiusMeters / 2.0);
        return distanceMetersTo(targetLatitude, targetLongitude) <= entryRadius;
    }

    public boolean isClearlyOutside(double targetLatitude, double targetLongitude, double marginMeters) {
        return distanceMetersTo(targetLatitude, targetLongitude) > radiusMeters + marginMeters;
    }

    private double distanceMetersTo(double targetLatitude, double targetLongitude) {
        double centerLatRad = Math.toRadians(latitude);
        double targetLatRad = Math.toRadians(targetLatitude);
        double deltaLat = Math.toRadians(targetLatitude - latitude);
        double deltaLon = Math.toRadians(targetLongitude - longitude);

        double a = Math.pow(Math.sin(deltaLat / 2), 2)
                + Math.cos(centerLatRad) * Math.cos(targetLatRad) * Math.pow(Math.sin(deltaLon / 2), 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }
}
