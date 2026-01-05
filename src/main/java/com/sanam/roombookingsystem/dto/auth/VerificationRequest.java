package com.sanam.roombookingsystem.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class VerificationRequest {
    @NotBlank
    private String token;

    public VerificationRequest(String token) {
        this.token = token;
    }
}
