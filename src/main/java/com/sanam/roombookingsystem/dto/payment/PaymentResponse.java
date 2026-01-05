package com.sanam.roombookingsystem.dto.payment;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentResponse {
    private String pidx;          // Khalti's payment identifier
    private String paymentUrl;   // URL to redirect user
    private String status;
    private String message;
}
