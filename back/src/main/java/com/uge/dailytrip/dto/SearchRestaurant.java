package com.uge.dailytrip.dto;

import java.util.List;
import java.util.Objects;

/// **Information d'un requête pour rechercher des restaurants**
/// >Paramètres obligatoires : area, limit
public record SearchRestaurant(Area area,
                               int limit,
                               String cuisine,
                               Integer price,
                               Boolean vegan,
                               Boolean vegetarian,
                               Boolean gluten,
                               Double rating,
                               List<Integer> exclude) {

    public SearchRestaurant {
        Objects.requireNonNull(area);
        if (limit < 0) throw new IllegalArgumentException("limit cannot be negative");
    }
}
