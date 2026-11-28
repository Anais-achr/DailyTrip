package com.uge.dailytrip.util;

/// ========== ========== ========== ========== ========== ========== ///
/// Utilitaire pour calculer
/// Dernière modification : baptiste 19 octobre
/// ========== ========== ========== ========== ========== ========== ///

public class GeoUtils {

    private static final double EARTH_RADIUS_KM = 6371.0;

    /// Calcule la distance entre deux points géographiques en kilomètres avec formule Haversine
    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    /// Check si un point est dans un rayon
    public static boolean isWithinRadius(double lat1, double lon1, double lat2, double lon2, double radiusKm) {
        return calculateDistance(lat1, lon1, lat2, lon2) <= radiusKm;
    }

    ///  calcule le temps de trajet (vitesse de marche 5 km/h)
    public static double calculateTravelTime(double lat1, double lon1, double lat2, double lon2) {
        double distance = calculateDistance(lat1, lon1, lat2, lon2);
        return (distance / 5.0) * 60;
    }
}

