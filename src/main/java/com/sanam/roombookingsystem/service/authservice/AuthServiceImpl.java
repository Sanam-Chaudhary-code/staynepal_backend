package com.sanam.roombookingsystem.service.authservice;

import com.sanam.roombookingsystem.config.JwtConfig;
import com.sanam.roombookingsystem.dto.auth.*;
import com.sanam.roombookingsystem.dto.user.UserResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.repository.UserRepository;
import com.sanam.roombookingsystem.security.JwtService;
import com.sanam.roombookingsystem.service.emailservice.EmailService;
import io.jsonwebtoken.Claims;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Service
@AllArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;
    private final JwtConfig jwtConfig;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email is already registered");
        }

        if (request.getPhone() != null && userRepository.existsByPhone(request.getPhone())) {
            throw new RuntimeException("Phone number is already registered");
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .role(User.Role.USER)
                .isActive(true)
                .isVerified(false)
                .build();

        // If they want to be OWNER → request role change (admin must approve)
        if (request.getRole() == User.Role.OWNER) {
            user.requestRoleChange(User.Role.OWNER);
        }

        // Email verification
        String token = UUID.randomUUID().toString();
        user.setVerificationToken(token);
        user.setTokenExpiry(LocalDateTime.now().plusHours(24));

        User savedUser = userRepository.save(user);
//        emailService.sendVerificationEmail(savedUser.getEmail(), token);

        String message = Boolean.TRUE.equals(savedUser.getRoleChangeRequested())
                ? "Registration successful! Your request to become an owner is pending admin approval."
                : "Registration successful! Please check your email to verify your account.";

        return AuthResponse.builder()
                .id(savedUser.getId())
                .accessToken(jwtService.generateAccessToken(savedUser))
                .tokenType("Bearer")
                .expiresIn(jwtConfig.getAccessTokenExpiration() / 1000)
                .user(UserResponse.from(savedUser))
                .message(message)
                .build();

    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        // Authenticate credentials
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));

//        if (!user.getIsActive()) {
//            throw new RuntimeException("Your account has been banned by admin. Contact support for details.");
//        }

//        if (!user.getIsVerified()) {
//           throw new RuntimeException("Please verify your email before logging in");
//        }

        return AuthResponse.builder()
                .id(user.getId())
                .accessToken(jwtService.generateAccessToken(user))
                .tokenType("Bearer")
                .expiresIn(jwtConfig.getAccessTokenExpiration() / 1000)
                .user(UserResponse.from(user))
                .message("Login successful!")
                .build();
    }

    @Override
    @Transactional
    public AuthResponse refresh(String refreshToken) {

        Claims claims = jwtService.extractAllClaims(refreshToken);

        if (!"REFRESH".equals(claims.get("type", String.class))) {
            throw new RuntimeException("Invalid refresh token");
        }

        String userId = claims.getSubject();

        User user = userRepository.findById(Long.valueOf(userId))
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!user.getIsActive()) {
            throw new RuntimeException("User is inactive");
        }

        return AuthResponse.builder()
                .id(user.getId())
                .accessToken(jwtService.generateAccessToken(user))
                .tokenType("Bearer")
                .expiresIn(jwtConfig.getAccessTokenExpiration() / 1000)
                .user(UserResponse.from(user))
                .message("Token refreshed successfully")
                .build();
    }


    @Override
    public void logout() {
        SecurityContextHolder.clearContext();
    }

    @Override
    @Transactional
    public void verifyEmail(VerificationRequest request) {
        User user = userRepository.findByVerificationToken(request.getToken())
                .orElseThrow(() -> new RuntimeException("Invalid or expired verification link"));

        if (user.getTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Verification link has expired");
        }

        user.setIsVerified(true);
        user.setVerificationToken(null);
        user.setTokenExpiry(null);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void requestPasswordReset(PasswordResetRequest request) {

        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            String token = jwtService.generateAccessToken(user);
            user.setResetToken(token);
            user.setTokenExpiry(LocalDateTime.now().plusHours(1));
            userRepository.save(user);

            // TODO: Uncomment when email service is ready
            emailService.sendPasswordResetEmail(user.getEmail(), token);
        });
    }

    @Override
    @Transactional
    public void resetPassword(PasswordResetConfirmRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new RuntimeException("New passwords do not match");
        }

        User user = userRepository.findByResetToken(request.getToken())
                .orElseThrow(() -> new RuntimeException("Invalid or expired reset link"));

        if (user.getTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Reset link has expired");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setResetToken(null);
        user.setTokenExpiry(null);
        userRepository.save(user);
    }

    @Override
    public User getCurrentAuthenticatedUser() {
        String email = Objects.requireNonNull(SecurityContextHolder.getContext()
                        .getAuthentication())
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Authenticated user not found"));
    }

    @Override
    public User getCurrentAuthenticatedUserOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || Objects.equals(authentication.getPrincipal(), "anonymousUser")) {
            return null;
        }

        String email = authentication.getName();
        return userRepository.findByEmail(email).orElse(null);
    }
}

