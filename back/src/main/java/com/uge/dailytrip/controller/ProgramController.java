package com.uge.dailytrip.controller;

import com.uge.dailytrip.dto.ProgramActivityJson;
import com.uge.dailytrip.service.ProgramService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/programs")
@CrossOrigin(origins = "*")
public class ProgramController {

    private final ProgramService programService;

    public ProgramController(ProgramService programService) {
        this.programService = programService;
    }

    @PostMapping
    public ResponseEntity<ProgramActivityJson> createProgram(@RequestBody ProgramActivityJson request) {
        return ResponseEntity.ok(programService.createProgram(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProgramActivityJson> updateProgram(
            @PathVariable int id,
            @RequestBody ProgramActivityJson request
    ) {
        return ResponseEntity.ok(programService.updateProgram(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgramActivityJson> getProgram(@PathVariable int id) {
        return ResponseEntity.ok(programService.getProgram(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProgram(@PathVariable int id) {
        programService.deleteProgram(id);
        return ResponseEntity.noContent().build();
    }
}
