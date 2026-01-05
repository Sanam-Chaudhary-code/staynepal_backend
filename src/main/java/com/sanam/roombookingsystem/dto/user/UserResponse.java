package com.sanam.roombookingsystem.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.sanam.roombookingsystem.entity.User;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonPropertyOrder({
        "id", "fullName", "email", "phone", "address", "city", "state", "profileImageUrl",
        "role", "isActive", "isVerified", "hasPendingRoleRequest", "requestedRole"
})
public class UserResponse {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private String city;
    private String state;
    private String profileImageUrl;
    private String role;

    private Boolean isActive;
    private Boolean isVerified;

    private Boolean hasPendingRoleRequest;
    private String requestedRole;

    public static UserResponse from(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .address(user.getAddress())
                .city(user.getCity())
                .state(user.getState())
                .profileImageUrl(user.getProfileImageUrl())
                .role(user.getRole().name())
                .isActive(user.getIsActive())
                .isVerified(user.getIsVerified())
                .hasPendingRoleRequest(user.hasPendingRoleChangeRequest())
                .requestedRole(user.getRequestedRole() != null ? user.getRequestedRole().name() : null)
                .build();
    }
}