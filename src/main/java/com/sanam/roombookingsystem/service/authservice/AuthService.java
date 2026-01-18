package com.sanam.roombookingsystem.service.authservice;

import com.sanam.roombookingsystem.dto.auth.*;
import com.sanam.roombookingsystem.entity.User;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(String request);

    void logout();

    void verifyEmail(VerificationRequest request);

    void requestPasswordReset(PasswordResetRequest request);

    void  resetPassword(PasswordResetConfirmRequest request);

    User getCurrentAuthenticatedUser();

    User getCurrentAuthenticatedUserOrNull();
}
