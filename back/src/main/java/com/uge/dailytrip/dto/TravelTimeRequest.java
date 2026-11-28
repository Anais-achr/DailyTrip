package com.uge.dailytrip.dto;
import java.util.Objects;

/// **Information pour le calcul d'un temps de trajet**
public record TravelTimeRequest(GeoLocation start, GeoLocation end) {
    public TravelTimeRequest{
        Objects.requireNonNull(start);
        Objects.requireNonNull(end);
    }

}
