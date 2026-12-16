package com.skillbridge.controller;

import com.skillbridge.dto.ProjectDtos;
import com.skillbridge.service.impl.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Real-World Project Engine", description = "CORE INNOVATION 3 — project generation, milestones, submission and honest evaluation")
public class ProjectMilestoneController {

    private final ProjectService projectService;

    public ProjectMilestoneController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PatchMapping("/api/project-milestones/{milestoneId}")
    @Operation(summary = "Update a project milestone status (PENDING / IN_PROGRESS / COMPLETED)")
    public ProjectDtos.ProjectDetail updateMilestone(@PathVariable Long milestoneId,
                                                     @Valid @RequestBody ProjectDtos.UpdateMilestoneRequest request) {
        return projectService.updateMilestone(milestoneId, request.status());
    }
}
