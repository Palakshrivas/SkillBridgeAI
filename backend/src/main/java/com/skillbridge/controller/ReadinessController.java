package com.skillbridge.controller;

import com.skillbridge.dto.ProgressDtos;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.service.impl.ReadinessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Industry Readiness & Progress Reports", description = "Weighted readiness score computed from evidence, plus stored progress snapshots")
public class ReadinessController {

    private final ReadinessService readinessService;
    private final CurrentUserService currentUserService;

    public ReadinessController(ReadinessService readinessService, CurrentUserService currentUserService) {
        this.readinessService = readinessService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/api/readiness")
    @Operation(summary = "Compute my Industry Readiness Score from stored evidence")
    public ProgressDtos.ReadinessResponse readiness() {
        return readinessService.compute(currentUserService.student());
    }

    @GetMapping("/api/progress/reports")
    @Operation(summary = "List my stored progress reports")
    public List<ProgressDtos.ProgressReportDto> reports() {
        return readinessService.myReports();
    }

    @PostMapping("/api/progress/reports")
    @Operation(summary = "Generate and store a new progress snapshot")
    public ResponseEntity<ProgressDtos.ProgressReportDto> generateReport(@Valid @RequestBody(required = false) ProgressDtos.GenerateReportRequest request) {
        String label = request == null ? null : request.label();
        return ResponseEntity.status(HttpStatus.CREATED).body(readinessService.generateReport(label, true));
    }
}
