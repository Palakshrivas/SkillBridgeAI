package com.skillbridge.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(max = 120, message = "Name is too long") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") @Size(max = 160) String email,
            @NotBlank(message = "Password is required") @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters") String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Reset token is required") String token,
            @NotBlank(message = "New password is required") @Size(min = 8, max = 100, message = "Password must be at least 8 characters") String newPassword) {
    }

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            List<String> roles,
            boolean onboardingCompleted,
            boolean demo) {
    }

    public record AuthResponse(
            String token,
            String tokenType,
            long expiresInMs,
            UserResponse user) {
    }

    public record ForgotPasswordResponse(
            String message,
            /** Only populated when no email provider is configured (development/demo); clearly flagged. */
            String devResetToken,
            String devNotice) {
    }

    public record MessageResponse(String message) {
    }
}
