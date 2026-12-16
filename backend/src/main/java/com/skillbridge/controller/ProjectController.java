package com.skillbridge.controller;

import com.skillbridge.dto.ProjectDtos;
import com.skillbridge.service.impl.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "Real-World Project Engine", description = "CORE INNOVATION 3 — project generation, milestones, submission and honest evaluation")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    @Operation(summary = "List my generated projects")
    public List<ProjectDtos.ProjectSummary> listMine() {
        return projectService.listMine();
    }

    @GetMapping("/templates")
    @Operation(summary = "List the curated project library (templates)")
    public List<ProjectDtos.ProjectSummary> listTemplates() {
        return projectService.listTemplates();
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate a project blueprint tailored to my skill gaps")
    public ResponseEntity<ProjectDtos.ProjectDetail> generate(@Valid @RequestBody ProjectDtos.GenerateProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.generate(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a project (my project or a library template) with milestones and submissions")
    public ProjectDtos.ProjectDetail get(@PathVariable Long id) {
        return projectService.get(id);
    }

    @PostMapping("/{id}/start")
    @Operation(summary = "Mark a generated project as in progress")
    public ProjectDtos.ProjectDetail start(@PathVariable Long id) {
        return projectService.start(id);
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit a project (links + notes) and immediately run the requirement-coverage evaluation")
    public ProjectDtos.ProjectEvaluationResponse submit(@PathVariable Long id,
                                                        @Valid @RequestBody ProjectDtos.ProjectSubmitRequest request) {
        return projectService.submit(id, request);
    }

    @PostMapping("/{id}/submissions/{submissionId}/evaluate")
    @Operation(summary = "Re-run the evaluation for a stored submission")
    public ProjectDtos.ProjectEvaluationResponse evaluate(@PathVariable Long id, @PathVariable Long submissionId) {
        return projectService.evaluate(id, submissionId);
    }
}
