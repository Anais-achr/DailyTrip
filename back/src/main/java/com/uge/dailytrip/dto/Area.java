package com.uge.dailytrip.dto;

public record Area(double longitude, double latitude, double radius) {

    public Area {
        if(longitude < 0 || latitude < 0 || radius <= 0)
            throw new IllegalArgumentException("Invalid coordinates or radius");
    }
}
