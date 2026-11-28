package com.uge.dailytrip.repository;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProgramRepositoryTest extends AbstractRepositoryTest {

    @Test
    void createAndFetchProgram() {
        ProgramRepository repository = new ProgramRepository(dsl);

        var metadata = repository.createProgram("Lyon", 15, "[{\"name\":\"Tour\"}]");
        assertNotNull(metadata.id());

        var retrieved = repository.findById(metadata.id());
        assertTrue(retrieved.isPresent());
        assertEquals("Lyon", retrieved.get().searchZone());
    }

    @Test
    void updateAndDeleteProgram() {
        ProgramRepository repository = new ProgramRepository(dsl);
        var created = repository.createProgram("Paris", 5, "[]");

        repository.updateProgram(created.id(), "Paris", 10, "[1]");
        var updated = repository.findById(created.id()).orElseThrow();
        assertEquals(10, updated.distance());

        assertTrue(repository.deleteProgram(created.id()));
        assertFalse(repository.findById(created.id()).isPresent());
    }
}


