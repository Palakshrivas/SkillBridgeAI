package com.skillbridge.controller;

import com.skillbridge.dto.SimulationDtos;
import com.skillbridge.service.impl.SimulationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/simulator")
@Tag(name = "Industry Workflow Simulator", description = "Realistic workplace scenarios (Git, debugging, testing, code review, API design, agile) with rubric grading")
public class SimulatorController {

    private final SimulationService simulationService;

    public SimulatorController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @GetMapping
    @Operation(summary = "List available scenarios and my attempts")
    public SimulationService.Overview overview() {
        return simulationService.overview();
    }

    @PostMapping("/scenarios/{templateId}/start")
    @Operation(summary = "Start an attempt for a scenario (key points are hidden until submission)")
    public ResponseEntity<SimulationDtos.ScenarioDto> start(@PathVariable Long templateId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(simulationService.start(templateId));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    @Operation(summary = "Submit my response and receive deterministic rubric grading")
    public SimulationDtos.SimulationResult submit(@PathVariable Long attemptId,
                                                  @Valid @RequestBody SimulationDtos.SubmitScenarioRequest request) {
        return simulationService.submit(attemptId, request.answer());
    }
}
