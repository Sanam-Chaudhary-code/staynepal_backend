package com.sanam.roombookingsystem.controller.auth;

import com.sanam.roombookingsystem.dto.auth.*;
import com.sanam.roombookingsystem.dto.user.UserResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthServiceImpl authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseEntity.ok(authService.refresh(request.getRefreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        authService.logout();
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @Valid @RequestBody PasswordResetRequest request) {

        authService.requestPasswordReset(request);
        return ResponseEntity.ok(Map.of("message", "If your email exists, a reset link has been sent."));
    }

    @GetMapping("/verify-email")
    public ResponseEntity<Map<String, String>> verifyEmail(
            @RequestParam("token") String token) {

        authService.verifyEmail(new VerificationRequest(token));
        return ResponseEntity.ok(
                Map.of("message", "Email verified successfully! You can now log in."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody PasswordResetConfirmRequest request) {

        authService.resetPassword(request);
        return ResponseEntity.ok(
                Map.of("message", "Password reset successfully! Please log in."));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(UserResponse.from(user));
    }

}
