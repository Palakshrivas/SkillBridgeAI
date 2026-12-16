package com.skillbridge.controller;

import com.skillbridge.dto.ProfileDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.repository.SkillRepository;
import com.skillbridge.service.impl.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Student Profile", description = "Student profile, skills and password")
public class ProfileController {

    private final ProfileService profileService;
    private final SkillRepository skillRepository;

    public ProfileController(ProfileService profileService, SkillRepository skillRepository) {
        this.profileService = profileService;
        this.skillRepository = skillRepository;
    }

    @GetMapping("/api/profile")
    @Operation(summary = "Get the current student's profile with evidence-backed skill scores")
    public ProfileDtos.ProfileResponse getProfile() {
        return profileService.getMyProfile();
    }

    @PutMapping("/api/profile")
    @Operation(summary = "Update the current student's profile")
    public ProfileDtos.ProfileResponse updateProfile(@Valid @RequestBody ProfileDtos.ProfileUpdateRequest request) {
        return profileService.updateMyProfile(request);
    }

    @PostMapping("/api/profile/change-password")
    @Operation(summary = "Change the current user's password")
    public Map<String, String> changePassword(@Valid @RequestBody ProfileDtos.ChangePasswordRequest request) {
        profileService.changePassword(request);
        return Map.of("message", "Password changed successfully");
    }

    @GetMapping("/api/skills")
    @Operation(summary = "List the skill catalogue")
    public List<SkillDtos.SkillDto> skills() {
        return skillRepository.findAll().stream()
                .map(s -> new SkillDtos.SkillDto(s.getId(), s.getName(), s.getCategory().name(), s.getDescription()))
                .toList();
    }
}
