package com.uge.dailytrip.dto;

/// **Réprésentation d'une localisation géographique**
public record GeoLocation(double latitude, double longitude, String country, String city) {

    public GeoLocation{
        if (latitude > 90.0 || latitude < -90.0) throw new IllegalArgumentException("Latitude must be between -90 and 90");
        if (longitude > 180.0 || longitude < -180.0) throw new IllegalArgumentException("Longitude must be between -180 and 180");
    }

    // Constructeur pour compatibilité avec le code existant (sans country et city)
    public GeoLocation(double latitude, double longitude) {
        this(latitude, longitude, null, null);
    }

}
