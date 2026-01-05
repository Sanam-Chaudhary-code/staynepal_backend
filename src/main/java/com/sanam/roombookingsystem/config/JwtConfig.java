package com.sanam.roombookingsystem.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "jwt")
public class JwtConfig {
    private String secret;      // Must be Base64 encoded, 44+ chars
    private long expiration = 86400000L; // 24 hours default
}