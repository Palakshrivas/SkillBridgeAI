package com.skillbridge.service.impl;

import com.skillbridge.dto.AuthDtos;
import com.skillbridge.entity.PortfolioProfile;
import com.skillbridge.entity.Role;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.User;
import com.skillbridge.entity.enums.RoleName;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.PortfolioProfileRepository;
import com.skillbridge.repository.RoleRepository;
import com.skillbridge.repository.StudentProfileRepository;
import com.skillbridge.repository.UserRepository;
import com.skillbridge.security.CurrentUserService;
import com.skillbridge.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private record ResetEntry(String token, Instant expiresAt) {
    }

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final PortfolioProfileRepository portfolioProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SkillEvidenceService evidenceService;
    private final CurrentUserService currentUserService;

    /** In-memory reset tokens (single instance). Wire a mail provider + table for multi-instance deployments. */
    private final Map<String, ResetEntry> resetTokensByEmail = new ConcurrentHashMap<>();

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       StudentProfileRepository studentProfileRepository,
                       PortfolioProfileRepository portfolioProfileRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService,
                       SkillEvidenceService evidenceService, CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.portfolioProfileRepository = portfolioProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.evidenceService = evidenceService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseThrow(() -> new IllegalStateException("STUDENT role missing — seed data was not initialised"));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.addRole(studentRole);
        user = userRepository.save(user);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile = studentProfileRepository.save(profile);
        user.setStudentProfile(profile);
        userRepository.save(user);

        evidenceService.ensureSkillRows(profile);

        PortfolioProfile portfolio = new PortfolioProfile();
        portfolio.setStudentProfile(profile);
        portfolio.setSlug(uniqueSlug(request.fullName()));
        portfolio.setHeadline("Aspiring software developer");
        portfolioProfileRepository.save(portfolio);

        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse me() {
        return toUserResponse(currentUserService.user());
    }

    @Transactional(readOnly = true)
    public AuthDtos.ForgotPasswordResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase();
        String generic = "If an account exists for that email, password reset instructions have been generated.";
        var userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return new AuthDtos.ForgotPasswordResponse(generic, null, null);
        }
        String token = UUID.randomUUID().toString();
        resetTokensByEmail.put(email, new ResetEntry(token, Instant.now().plusSeconds(1800)));
        // No email provider is configured in this deployment: the token is returned ONLY in the API response
        // and clearly labelled as a development token, never sent silently as if an email had been delivered.
        return new AuthDtos.ForgotPasswordResponse(generic, token,
                "DEVELOPMENT MODE: no email provider is configured, so the reset token is returned here instead of being emailed. It expires in 30 minutes.");
    }

    @Transactional
    public AuthDtos.MessageResponse resetPassword(AuthDtos.ResetPasswordRequest request) {
        String matchedEmail = null;
        for (Map.Entry<String, ResetEntry> entry : resetTokensByEmail.entrySet()) {
            if (entry.getValue().token().equals(request.token())) {
                matchedEmail = entry.getKey();
                break;
            }
        }
        if (matchedEmail == null) {
            throw ApiException.badRequest("Invalid or expired reset token");
        }
        ResetEntry resetEntry = resetTokensByEmail.get(matchedEmail);
        if (resetEntry == null || resetEntry.expiresAt().isBefore(Instant.now())) {
            resetTokensByEmail.remove(matchedEmail);
            throw ApiException.badRequest("Reset token has expired. Please request a new one.");
        }
        User user = userRepository.findByEmailIgnoreCase(matchedEmail)
                .orElseThrow(() -> ApiException.badRequest("Invalid reset token"));
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        resetTokensByEmail.remove(matchedEmail);
        return new AuthDtos.MessageResponse("Password updated successfully. You can now log in with your new password.");
    }

    public AuthDtos.UserResponse toUserResponse(User user) {
        List<String> roles = user.getRoles().stream().map(r -> r.getName().name()).sorted().toList();
        boolean onboarding = user.getStudentProfile() != null && user.getStudentProfile().isOnboardingCompleted();
        return new AuthDtos.UserResponse(user.getId(), user.getFullName(), user.getEmail(), roles, onboarding, user.isDemo());
    }

    private AuthDtos.AuthResponse issueToken(User user) {
        String token = jwtService.generateToken(user);
        return new AuthDtos.AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toUserResponse(user));
    }

    private String uniqueSlug(String name) {
        String base = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.isBlank()) {
            base = "student";
        }
        if (base.length() > 40) {
            base = base.substring(0, 40);
        }
        SecureRandom random = new SecureRandom();
        String slug;
        do {
            slug = base + "-" + Integer.toHexString(1000 + random.nextInt(9000));
        } while (portfolioProfileRepository.findBySlug(slug).isPresent());
        return slug;
    }
}
