package com.uge.dailytrip.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProgramActivityJson(
        Integer id,     
        String searchZone,
        Integer distance,
        String activitiesJson,
        LocalDateTime createdAt
) {
}

