package com.sanam.roombookingsystem.dto.admin;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.sanam.roombookingsystem.entity.User;
import lombok.Builder;
import lombok.Getter;

import java.time.format.DateTimeFormatter;

@Getter
@Builder
@JsonPropertyOrder({
        "id", "fullName", "email", "phone",
        "currentRole", "requestedRole", "isActive", "requestedAt"
})
public class AdminPendingOwnerResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phone;
    private final String currentRole;
    private final String requestedRole;
    private final Boolean isActive;
    private final String requestedAt;

    public static AdminPendingOwnerResponse from(User user) {
        String formattedRequestedAt = null;
        if (user.getRoleChangeRequestedAt() != null) {
            formattedRequestedAt = user.getRoleChangeRequestedAt()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        }

        return AdminPendingOwnerResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .currentRole(user.getRole().name())
                .requestedRole(user.getRequestedRole() != null ? user.getRequestedRole().name() : null)
                .isActive(user.getIsActive())
                .requestedAt(formattedRequestedAt)
                .build();
    }
}