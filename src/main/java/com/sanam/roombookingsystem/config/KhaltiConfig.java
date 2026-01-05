package com.sanam.roombookingsystem.config;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "payment.khalti")
public class KhaltiConfig {
    private String merchantId;
    private String secretKey;
    private String publicKey;
    private String baseUrl;
    private String initiateUrl;
    private String verifyUrl;
    private String lookupUrl;
    private String successUrl;
    private String failureUrl;
    private String callbackUrl;
}