package com.sanam.roombookingsystem.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "jwt")
public class JwtConfig {
    private String secret;
    private String issuer;
    private String audience;
    private long accessTokenExpiration = 86_400_000; // 24 hours default
    private long refreshTokenExpiration = 604_800_000;  // 7 days in ms
}