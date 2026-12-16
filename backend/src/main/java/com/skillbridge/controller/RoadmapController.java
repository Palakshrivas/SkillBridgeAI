package com.skillbridge.controller;

import com.skillbridge.dto.RoadmapDtos;
import com.skillbridge.service.impl.RoadmapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/roadmap")
@Tag(name = "Learning Roadmap", description = "Personalized roadmap generated from the skill-gap analysis")
public class RoadmapController {

    private final RoadmapService roadmapService;

    public RoadmapController(RoadmapService roadmapService) {
        this.roadmapService = roadmapService;
    }

    @GetMapping
    @Operation(summary = "Get my active roadmap (null if none exists yet)")
    public RoadmapDtos.RoadmapDto active() {
        return roadmapService.getActive();
    }

    @PostMapping("/generate")
    @Operation(summary = "Regenerate my roadmap from current skill gaps")
    public RoadmapDtos.RoadmapDto generate(@Valid @RequestBody(required = false) RoadmapDtos.GenerateRoadmapRequest request) {
        return roadmapService.generate(request == null ? null : request.targetWeeks());
    }

    @PatchMapping("/activities/{id}")
    @Operation(summary = "Update an activity's status")
    public RoadmapDtos.RoadmapDto updateActivity(@PathVariable Long id, @Valid @RequestBody RoadmapDtos.UpdateActivityRequest request) {
        return roadmapService.updateActivity(id, request.status());
    }
}
