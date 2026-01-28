package com.sanam.roombookingsystem.dto.payment;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private String pidx;          // Khalti's payment identifier
    private Long paymentId;
    private BigDecimal amount;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private String paymentUrl;   // URL to redirect user
    private String status;
    private LocalDateTime paymentDate;
    private LocalDateTime refundDate;
    private String type;
    private String message;

    private String orderId;
    private String orderName;
    private String returnUrl;
    private String webhookUrl;
}