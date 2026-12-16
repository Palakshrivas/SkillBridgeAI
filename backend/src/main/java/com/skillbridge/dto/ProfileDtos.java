package com.skillbridge.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ProfileDtos {

    private ProfileDtos() {
    }

    public record ProfileUpdateRequest(
            @NotBlank(message = "Name is required") @Size(max = 120) String fullName,
            @Email(message = "Enter a valid email address") @NotBlank String email,
            @Size(max = 120) String degree,
            @Size(max = 160) String college,
            @Size(max = 80) String branch,
            @Min(value = 1, message = "Semester must be between 1 and 12") @Max(value = 12, message = "Semester must be between 1 and 12") Integer semester,
            @DecimalMin(value = "0.0", message = "CGPA cannot be negative") @DecimalMax(value = "10.0", message = "CGPA cannot exceed 10.0") Double cgpa,
            List<@Size(max = 60) String> programmingLanguages,
            List<@Size(max = 80) String> technicalSkills,
            @Size(max = 255) String careerGoal,
            @Size(max = 4000) String previousProjects) {
    }

    public record ProfileResponse(
            Long id,
            String fullName,
            String email,
            String degree,
            String college,
            String branch,
            Integer semester,
            Double cgpa,
            List<String> programmingLanguages,
            List<String> technicalSkills,
            String careerGoal,
            String previousProjects,
            boolean onboardingCompleted,
            int learningStreak,
            boolean demo,
            Instant lastActiveAt,
            List<SkillDtos.SkillScoreDto> skills) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required") @Size(min = 8, max = 100, message = "Password must be at least 8 characters") String newPassword) {
    }
}
