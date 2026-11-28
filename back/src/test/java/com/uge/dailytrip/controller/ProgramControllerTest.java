package com.uge.dailytrip.controller;

import com.uge.dailytrip.dto.ProgramActivityJson;
import com.uge.dailytrip.service.ProgramService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ProgramControllerTest {

    private ProgramService service;
    private ProgramController controller;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(ProgramService.class);
        controller = new ProgramController(service);
    }

    @Test
    void createProgramReturnsPayload() {
        var dto = new ProgramActivityJson(1, "Zone", 5, "[]", LocalDateTime.now());
        Mockito.when(service.createProgram(dto)).thenReturn(dto);

        ResponseEntity<ProgramActivityJson> response = controller.createProgram(dto);
        assertSame(dto, response.getBody());
    }

    @Test
    void updateProgramCallsService() {
        var dto = new ProgramActivityJson(1, "Zone", 5, "[]", LocalDateTime.now());
        Mockito.when(service.updateProgram(1, dto)).thenReturn(dto);
        ResponseEntity<ProgramActivityJson> response = controller.updateProgram(1, dto);
        assertEquals(200, response.getStatusCode().value());
    }

    @Test
    void getProgramDelegatesToService() {
        var dto = new ProgramActivityJson(1, "Zone", 5, "[]", LocalDateTime.now());
        Mockito.when(service.getProgram(1)).thenReturn(dto);
        assertSame(dto, controller.getProgram(1).getBody());
    }
}


