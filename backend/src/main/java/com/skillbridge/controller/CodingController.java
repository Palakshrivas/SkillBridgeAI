package com.skillbridge.controller;

import com.skillbridge.dto.CodingDtos;
import com.skillbridge.service.impl.CodingLabService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Coding Lab", description = "Coding challenges, Judge0-backed run/submit and submission history")
public class CodingController {

    private final CodingLabService codingLabService;

    public CodingController(CodingLabService codingLabService) {
        this.codingLabService = codingLabService;
    }

    @GetMapping("/api/challenges")
    @Operation(summary = "List coding challenges with my solved/attempt status")
    public List<CodingDtos.ChallengeSummary> list(@RequestParam(required = false) String category,
                                                  @RequestParam(required = false) String difficulty,
                                                  @RequestParam(required = false) String search) {
        return codingLabService.list(category, difficulty, search);
    }

    @GetMapping("/api/challenges/{id}")
    @Operation(summary = "Get a coding challenge with sample test cases (hidden tests excluded)")
    public CodingDtos.ChallengeDetail get(@PathVariable Long id) {
        return codingLabService.get(id);
    }

    @PostMapping("/api/challenges/{id}/run")
    @Operation(summary = "Run code with custom input in the Judge0 sandbox (static-only in demo mode)")
    public CodingDtos.RunResponse run(@PathVariable Long id, @Valid @RequestBody CodingDtos.RunRequest request) {
        return codingLabService.run(request);
    }

    @PostMapping("/api/challenges/{id}/submit")
    @Operation(summary = "Submit code against all test cases; accepted runs become practical skill evidence")
    public CodingDtos.SubmissionResult submit(@PathVariable Long id, @Valid @RequestBody CodingDtos.RunRequest request) {
        return codingLabService.submit(id, request);
    }

    @PostMapping("/api/code/run")
    @Operation(summary = "Run a standalone snippet with custom input")
    public CodingDtos.RunResponse runStandalone(@Valid @RequestBody CodingDtos.RunRequest request) {
        return codingLabService.run(request);
    }

    @GetMapping("/api/submissions")
    @Operation(summary = "My coding submission history")
    public List<CodingDtos.SubmissionDto> history() {
        return codingLabService.mySubmissions();
    }
}
