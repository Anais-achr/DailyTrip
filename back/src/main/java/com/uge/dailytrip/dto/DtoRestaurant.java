package com.uge.dailytrip.dto;

import java.util.List;

public record DtoRestaurant(
        Integer id,
        String name,
        double latitude,
        double longitude,
        String address,
        String openHours,
        String awards,
        Boolean vegan,
        Boolean gluten,
        Boolean vegetarian,
        Double avgRating,
        Integer priceLevel,
        List<String> cuisines) {
}
