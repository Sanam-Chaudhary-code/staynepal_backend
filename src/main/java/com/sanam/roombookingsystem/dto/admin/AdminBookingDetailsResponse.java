package com.sanam.roombookingsystem.dto.admin;

import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.AuditLog;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Payment;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
public class AdminBookingDetailsResponse {

    private BookingResponse booking;
    private List<AdminPaymentResponse> payments;
    private List<AdminAuditLogResponse> logs;

    public static AdminBookingDetailsResponse from(Booking booking, List<Payment> payments, List<AuditLog> logs) {
        return AdminBookingDetailsResponse.builder()
                .booking(BookingResponse.from(booking, booking.getRoomId()))
                .payments(payments.stream().map(AdminPaymentResponse::from).collect(Collectors.toList()))
                .logs(logs.stream().map(AdminAuditLogResponse::from).collect(Collectors.toList()))
                .build();
    }
}