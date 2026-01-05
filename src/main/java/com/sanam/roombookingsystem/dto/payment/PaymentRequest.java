package com.sanam.roombookingsystem.dto.payment;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {
    private Long bookingId;
    private Long roomId;

    @NotNull
    private BigDecimal amount;

    private String listingType;

    @NotNull
    private String returnUrl;

    private String websiteUrl;

    private String customerName;
    private String customerEmail;
    private String customerPhone;

    @NotNull
    private String purchaseOrderId;

    @NotNull
    private String purchaseOrderName;
}