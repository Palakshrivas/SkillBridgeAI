package com.skillbridge.controller;

import com.skillbridge.dto.AdminDtos;
import com.skillbridge.dto.ProgressDtos;
import com.skillbridge.service.impl.AdminService;
import com.skillbridge.service.impl.ReadinessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Administrator-only endpoints. Access is enforced by SecurityConfig (/api/admin/** requires ROLE_ADMIN). */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Admin-only: platform statistics, student management, challenge management, readiness weights and learning content")
public class AdminController {

    private final AdminService adminService;
    private final ReadinessService readinessService;

    public AdminController(AdminService adminService, ReadinessService readinessService) {
        this.adminService = adminService;
        this.readinessService = readinessService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Platform statistics, common skill gaps and the student list")
    public AdminDtos.AdminStats stats() {
        return adminService.stats();
    }

    @PutMapping("/users/{userId}")
    @Operation(summary = "Enable/disable a user or change their roles (self-lockout and last-admin protections apply)")
    public AdminDtos.StudentRow updateUser(@PathVariable Long userId, @Valid @RequestBody AdminDtos.UpdateUserRequest request) {
        return adminService.updateUser(userId, request);
    }

    @DeleteMapping("/students/{profileId}")
    @Operation(summary = "Delete a non-admin, non-demo student account and all related data")
    public Map<String, String> deleteStudent(@PathVariable Long profileId) {
        adminService.deleteStudent(profileId);
        return Map.of("message", "Student account deleted");
    }

    @GetMapping("/challenges")
    @Operation(summary = "List all coding challenges including hidden test cases (admin view)")
    public List<AdminDtos.ChallengeRow> listChallenges() {
        return adminService.listChallenges();
    }

    @PostMapping("/challenges")
    @Operation(summary = "Create a coding challenge with test cases")
    public ResponseEntity<AdminDtos.ChallengeRow> createChallenge(@Valid @RequestBody AdminDtos.ChallengeAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createChallenge(request));
    }

    @PutMapping("/challenges/{id}")
    @Operation(summary = "Update a coding challenge and replace its test cases")
    public AdminDtos.ChallengeRow updateChallenge(@PathVariable Long id, @Valid @RequestBody AdminDtos.ChallengeAdminRequest request) {
        return adminService.updateChallenge(id, request);
    }

    @DeleteMapping("/challenges/{id}")
    @Operation(summary = "Delete a coding challenge that has no submissions")
    public Map<String, String> deleteChallenge(@PathVariable Long id) {
        adminService.deleteChallenge(id);
        return Map.of("message", "Challenge deleted");
    }

    @GetMapping("/content")
    @Operation(summary = "Curated learning content per skill (roadmap library)")
    public List<Map<String, Object>> content() {
        return adminService.contentOverview();
    }

    @GetMapping("/settings/weights")
    @Operation(summary = "Get the readiness score dimension weights")
    public Map<String, Double> weights() {
        return readinessService.getWeights();
    }

    @PutMapping("/settings/weights")
    @Operation(summary = "Update the readiness score dimension weights (normalised to sum to 1)")
    public Map<String, Double> updateWeights(@Valid @RequestBody ProgressDtos.WeightsRequest request) {
        return readinessService.updateWeights(request.weights());
    }
}
