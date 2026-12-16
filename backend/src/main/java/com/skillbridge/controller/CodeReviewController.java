package com.skillbridge.controller;

import com.skillbridge.dto.CodeReviewDtos;
import com.skillbridge.service.impl.CodeReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/code-reviews")
@Tag(name = "AI Code Review", description = "Deterministic static analysis always; live AI suggestions when configured; automated tests are never claimed unless run")
public class CodeReviewController {

    private final CodeReviewService codeReviewService;

    public CodeReviewController(CodeReviewService codeReviewService) {
        this.codeReviewService = codeReviewService;
    }

    @PostMapping
    @Operation(summary = "Review a code snippet and store the report (becomes evidence for Clean Code & Review)")
    public ResponseEntity<CodeReviewDtos.CodeReviewResponse> review(@Valid @RequestBody CodeReviewDtos.CodeReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(codeReviewService.review(request));
    }

    @GetMapping
    @Operation(summary = "My code review history")
    public List<CodeReviewDtos.CodeReviewSummary> history() {
        return codeReviewService.history();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a stored code review")
    public CodeReviewDtos.CodeReviewResponse get(@PathVariable Long id) {
        return codeReviewService.get(id);
    }
}
