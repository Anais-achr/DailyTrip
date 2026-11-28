package com.uge.dailytrip.service;

import com.uge.dailytrip.dto.ProgramActivityJson;
import com.uge.dailytrip.repository.ProgramRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ProgramServiceTest {

    private ProgramRepository repository;
    private ProgramService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(ProgramRepository.class);
        service = new ProgramService(repository);
    }

    @Test
    void createProgramNormalizesInput() {
        var metadata = new ProgramRepository.ProgramMetadata(1, "", 0, "[]", LocalDateTime.now());
        Mockito.when(repository.createProgram("", 0, "[]")).thenReturn(metadata);

        ProgramActivityJson created = service.createProgram(new ProgramActivityJson(null, null, -5, null, null));

        assertEquals(1, created.id());
        Mockito.verify(repository).createProgram("", 0, "[]");
    }

    @Test
    void updateProgramThrowsWhenNotFound() {
        Mockito.when(repository.findById(99)).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.updateProgram(99, new ProgramActivityJson(null, "", 1, "[]", null)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void updateProgramReturnsFreshEntity() {
        var metadata = new ProgramRepository.ProgramMetadata(2, "Paris", 10, "[]", LocalDateTime.now());
        Mockito.when(repository.findById(2)).thenReturn(Optional.of(metadata));
        Mockito.doNothing().when(repository).updateProgram(2, "Paris", 10, "[]");

        ProgramActivityJson updated = service.updateProgram(2, new ProgramActivityJson(2, "Paris", 10, "[]", null));

        assertEquals("Paris", updated.searchZone());
        Mockito.verify(repository).updateProgram(2, "Paris", 10, "[]");
    }

    @Test
    void getProgramThrowsWhenMissing() {
        Mockito.when(repository.findById(1)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.getProgram(1));
    }

    @Test
    void deleteProgramSignalsMissing() {
        Mockito.when(repository.deleteProgram(1)).thenReturn(false);
        assertThrows(ResponseStatusException.class, () -> service.deleteProgram(1));
    }

    @Test
    void deleteProgramPassesWhenRepositoryDeletes() {
        Mockito.when(repository.deleteProgram(1)).thenReturn(true);
        assertDoesNotThrow(() -> service.deleteProgram(1));
    }
}


