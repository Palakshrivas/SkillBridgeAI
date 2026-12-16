package com.skillbridge.controller;

import com.skillbridge.dto.AuthDtos;
import com.skillbridge.service.impl.AuthService;
import com.skillbridge.service.impl.RateLimitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Registration, JWT login, password reset and current user")
public class AuthController {

    private final AuthService authService;
    private final RateLimitService rateLimitService;

    public AuthController(AuthService authService, RateLimitService rateLimitService) {
        this.authService = authService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new student account and return a JWT")
    public ResponseEntity<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        rateLimitService.check("auth:register:" + request.email().trim().toLowerCase(), 10, 60);
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password and return a JWT")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        rateLimitService.check("auth:login:" + request.email().trim().toLowerCase(), 10, 60);
        return authService.login(request);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset token")
    public AuthDtos.ForgotPasswordResponse forgotPassword(@Valid @RequestBody AuthDtos.ForgotPasswordRequest request) {
        rateLimitService.check("auth:forgot:" + request.email().trim().toLowerCase(), 5, 300);
        return authService.forgotPassword(request);
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset the password using a reset token")
    public AuthDtos.MessageResponse resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        return authService.resetPassword(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Return the authenticated user")
    public AuthDtos.UserResponse me() {
        return authService.me();
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout (stateless JWT: the client discards the token)")
    public Map<String, String> logout() {
        return Map.of("message", "Logged out. Discard the token on the client.");
    }
}
