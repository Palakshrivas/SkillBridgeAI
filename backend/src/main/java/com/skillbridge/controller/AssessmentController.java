package com.skillbridge.controller;

import com.skillbridge.dto.AssessmentDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.enums.AssessmentType;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.service.impl.AssessmentService;
import com.skillbridge.service.impl.SkillGapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Assessment & Skill Gap Analyzer", description = "CORE INNOVATION 1 — practical assessments and evidence-based skill gap analysis")
public class AssessmentController {

    private final AssessmentService assessmentService;
    private final SkillGapService skillGapService;
    private final CurrentUserService currentUserService;

    public AssessmentController(AssessmentService assessmentService, SkillGapService skillGapService, CurrentUserService currentUserService) {
        this.assessmentService = assessmentService;
        this.skillGapService = skillGapService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/api/assessments")
    @Operation(summary = "List my assessments")
    public List<AssessmentDtos.AssessmentSummary> list() {
        return assessmentService.listMine();
    }

    @PostMapping("/api/assessments/start")
    @Operation(summary = "Start (or resume) a DIAGNOSTIC or FINAL assessment")
    public ResponseEntity<AssessmentDtos.AssessmentDetail> start(@RequestParam(defaultValue = "DIAGNOSTIC") AssessmentType type) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assessmentService.start(type));
    }

    @GetMapping("/api/assessments/{id}")
    @Operation(summary = "Get an assessment with its questions")
    public AssessmentDtos.AssessmentDetail get(@PathVariable Long id) {
        return assessmentService.getMine(id);
    }

    @PostMapping("/api/assessments/{id}/submit")
    @Operation(summary = "Submit answers, grade them, update the skill profile, regenerate the roadmap and store the gap report")
    public AssessmentDtos.ResultResponse submit(@PathVariable Long id, @Valid @RequestBody AssessmentDtos.SubmitAssessmentRequest request) {
        return assessmentService.submit(id, request.answers());
    }

    @GetMapping("/api/assessments/{id}/result")
    @Operation(summary = "Get the stored result of a completed assessment")
    public AssessmentDtos.ResultResponse result(@PathVariable Long id) {
        return assessmentService.getResult(id);
    }

    @GetMapping("/api/skill-gap")
    @Operation(summary = "Compute the theory-vs-practice skill gap report from stored evidence")
    public SkillDtos.SkillGapReport gapReport() {
        return skillGapService.analyze(currentUserService.student());
    }
}
