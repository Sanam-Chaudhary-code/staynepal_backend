package com.sanam.roombookingsystem.dto.auth;

import com.sanam.roombookingsystem.dto.user.UserResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AuthResponse {

    private Long id;
    private String accessToken;
    private String tokenType;
    private Long expiresIn;
    private UserResponse user;
    private String message;
}
