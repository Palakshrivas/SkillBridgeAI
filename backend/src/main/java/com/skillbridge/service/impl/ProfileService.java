package com.skillbridge.service.impl;

import com.skillbridge.dto.ProfileDtos;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.User;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.StudentProfileRepository;
import com.skillbridge.repository.UserRepository;
import com.skillbridge.security.CurrentUserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProfileService {

    private final CurrentUserService currentUserService;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final SkillGapService skillGapService;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(CurrentUserService currentUserService, UserRepository userRepository,
                          StudentProfileRepository studentProfileRepository, SkillGapService skillGapService,
                          PasswordEncoder passwordEncoder) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.skillGapService = skillGapService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfileDtos.ProfileResponse getMyProfile() {
        return toResponse(currentUserService.student());
    }

    @Transactional
    public ProfileDtos.ProfileResponse updateMyProfile(ProfileDtos.ProfileUpdateRequest request) {
        User user = currentUserService.user();
        StudentProfile profile = currentUserService.student();
        String newEmail = request.email().trim().toLowerCase();
        if (!newEmail.equalsIgnoreCase(user.getEmail())) {
            userRepository.findByEmailIgnoreCase(newEmail).ifPresent(existing -> {
                throw ApiException.conflict("That email is already used by another account");
            });
            user.setEmail(newEmail);
        }
        user.setFullName(request.fullName().trim());
        userRepository.save(user);

        profile.setDegree(trimToNull(request.degree()));
        profile.setCollege(trimToNull(request.college()));
        profile.setBranch(trimToNull(request.branch()));
        profile.setSemester(request.semester());
        profile.setCgpa(request.cgpa());
        profile.setProgrammingLanguages(joinList(request.programmingLanguages()));
        profile.setTechnicalSkills(joinList(request.technicalSkills()));
        profile.setCareerGoal(trimToNull(request.careerGoal()));
        profile.setPreviousProjects(trimToNull(request.previousProjects()));
        profile.setOnboardingCompleted(profile.getDegree() != null && profile.getCollege() != null && profile.getCareerGoal() != null);
        studentProfileRepository.save(profile);
        return toResponse(profile);
    }

    @Transactional
    public void changePassword(ProfileDtos.ChangePasswordRequest request) {
        User user = currentUserService.user();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    public ProfileDtos.ProfileResponse toResponse(StudentProfile profile) {
        User user = profile.getUser();
        return new ProfileDtos.ProfileResponse(
                profile.getId(), user.getFullName(), user.getEmail(), profile.getDegree(), profile.getCollege(),
                profile.getBranch(), profile.getSemester(), profile.getCgpa(),
                splitList(profile.getProgrammingLanguages()), splitList(profile.getTechnicalSkills()),
                profile.getCareerGoal(), profile.getPreviousProjects(), profile.isOnboardingCompleted(),
                profile.getLearningStreak(), user.isDemo(), profile.getLastActiveAt(),
                skillGapService.skillScores(profile));
    }

    public static List<String> splitList(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isBlank()).distinct().toList();
    }

    private static String joinList(List<String> values) {
        if (values == null) {
            return null;
        }
        Set<String> cleaned = values.stream().filter(v -> v != null && !v.isBlank()).map(String::trim)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return cleaned.isEmpty() ? null : String.join(", ", cleaned);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
