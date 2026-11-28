package com.uge.dailytrip.service;

import com.uge.dailytrip.dto.ProgramActivityJson;
import com.uge.dailytrip.repository.ProgramRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class ProgramService {

    private final ProgramRepository programRepository;

    public ProgramService(ProgramRepository programRepository) {
        Objects.requireNonNull(programRepository);
        this.programRepository = programRepository;
    }

    @Transactional
    public ProgramActivityJson createProgram(ProgramActivityJson request) {
        Objects.requireNonNull(request);

        String searchZone = request.searchZone() == null ? "" : request.searchZone().trim();
        Integer distance = request.distance() == null || request.distance() < 0 ? 0 : request.distance();
        String activitiesJson = request.activitiesJson() == null ? "[]" : request.activitiesJson();

        ProgramRepository.ProgramMetadata metadata = programRepository.createProgram(
                searchZone,
                distance,
                activitiesJson
        );

        return new ProgramActivityJson(
                metadata.id(),
                metadata.searchZone(),
                metadata.distance(),
                metadata.jsonProgram(),
                metadata.createdAt()
        );
    }

    @Transactional
    public ProgramActivityJson updateProgram(int id, ProgramActivityJson request) {
        Objects.requireNonNull(request);

        if (programRepository.findById(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Programme introuvable");
        }

        String searchZone = request.searchZone() == null ? "" : request.searchZone().trim();
        Integer distance = request.distance() == null || request.distance() < 0 ? 0 : request.distance();
        String activitiesJson = request.activitiesJson() == null ? "[]" : request.activitiesJson();

        programRepository.updateProgram(id, searchZone, distance, activitiesJson);

        return getProgram(id);
    }

    @Transactional(readOnly = true)
    public ProgramActivityJson getProgram(int id) {
        return programRepository.findById(id)
                .map(metadata -> new ProgramActivityJson(
                        metadata.id(),
                        metadata.searchZone(),
                        metadata.distance(),
                        metadata.jsonProgram(),
                        metadata.createdAt()
                ))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Programme introuvable"));
    }

    @Transactional
    public void deleteProgram(int id) {
        if (!programRepository.deleteProgram(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Programme introuvable");
        }
    }
}
