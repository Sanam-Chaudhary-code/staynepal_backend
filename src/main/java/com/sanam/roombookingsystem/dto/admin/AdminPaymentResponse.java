package com.sanam.roombookingsystem.dto.admin;

import com.sanam.roombookingsystem.entity.Payment;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminPaymentResponse {

    private Long id;
    private BigDecimal amount;
    private String status;
    private String gateway;
    private String transactionId;
    private LocalDateTime paymentDate;
    private Long userId;
    private Long bookingId;
    private Long roomId;

    public static AdminPaymentResponse from(Payment payment) {
        return AdminPaymentResponse.builder()
                .id(payment.getId())
                .amount(payment.getAmount())
                .status(payment.getStatus().name())
                .gateway(payment.getGateway().name())
                .transactionId(payment.getGatewayTransactionId())
                .paymentDate(payment.getPaymentDate())
                .userId(payment.getUser().getId())
                .bookingId(payment.getBooking() != null ? payment.getBooking().getId() : null)
                .roomId(payment.getRoom() != null ? payment.getRoom().getId() : null)
                .build();
    }
}