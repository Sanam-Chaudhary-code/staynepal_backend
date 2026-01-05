package com.sanam.roombookingsystem.dto.admin;

import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Payment;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
public class AdminUserDetailsResponse {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String role;
    private Boolean isActive;

    private List<BookingResponse> bookings;
    private List<AdminRoomResponse> rooms;
    private List<AdminPaymentResponse> payments;

    // For searchUsers() — lightweight version
    public static AdminUserDetailsResponse from(User user) {
        return AdminUserDetailsResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .isActive(user.getIsActive())
                .build();
    }

    // For getUserDetails() — full version
    public static AdminUserDetailsResponse from(User user, List<Booking> bookings, List<Room> rooms, List<Payment> payments) {
        return AdminUserDetailsResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .isActive(user.getIsActive())
                .bookings(bookings.stream()
                        .map(b -> BookingResponse.from(b, b.getRoomId()))
                        .collect(Collectors.toList()))
                .rooms(rooms.stream()
                        .map(AdminRoomResponse::from)
                        .collect(Collectors.toList()))
                .payments(payments.stream()
                        .map(AdminPaymentResponse::from)
                        .collect(Collectors.toList()))
                .build();
    }
}