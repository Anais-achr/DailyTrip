package com.uge.dailytrip.dto;

import java.util.Objects;

/// **Information du résultat d'un calcul d'un temps de trajet**
public record TravelTimeResponse(double time, String source) {
    public TravelTimeResponse {
        if (time < 0) throw new IllegalArgumentException("time cannot be negative");
        Objects.requireNonNull(source);
    }
}
