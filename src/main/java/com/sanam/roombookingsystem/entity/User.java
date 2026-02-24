package com.sanam.roombookingsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "users")
@Data
@Builder

@NoArgsConstructor
@AllArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "address", length = 255, nullable = false)
    private String address;

    @Column(name = "city", length = 255, nullable = false)
    private String city;

    @Column(name = "state", length = 255, nullable = false)
    private String state;

    @Column(name = "profile_image")
    private String profileImageUrl;

    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.USER;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "is_verified")
    private Boolean isVerified = false;

    @Column(name = "verification_token")
    private String verificationToken;

    @Column(name = "reset_token")
    private String resetToken;

    @Column(name = "token_expiry")
    private LocalDateTime tokenExpiry;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Role change functionality fields
    @Column(name = "role_change_requested")
    private Boolean roleChangeRequested = false;

    @Column(name = "requested_role")
    @Enumerated(EnumType.STRING)
    private Role requestedRole;

    private Boolean isDeleted = false;

    @Column(name = "role_change_requested_at")
    private LocalDateTime roleChangeRequestedAt;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public void setProfileImage(Object url) {
        if (url instanceof String) {
            this.profileImageUrl = (String) url;
        } else if (url != null) {
            this.profileImageUrl = url.toString();
        } else {
            this.profileImageUrl = null;
        }
    }

    // Role change management methods
    public void requestRoleChange(Role newRole) {
        if (this.role == newRole) {
            throw new RuntimeException("User already has the requested role: " + newRole);
        }

        // Validate that only USER and OWNER can switch between each other
        if (!isValidRoleChange(this.role, newRole)) {
            throw new RuntimeException("Invalid role change from " + this.role + " to " + newRole +
                    ". Only changes between USER and OWNER are allowed.");
        }

        this.roleChangeRequested = true;
        this.requestedRole = newRole;
        this.roleChangeRequestedAt = LocalDateTime.now();
    }

    public void approveRoleChange() {
        if (this.roleChangeRequested && this.requestedRole != null) {
            this.role = this.requestedRole;
            this.roleChangeRequested = false;
            this.requestedRole = null;
            this.roleChangeRequestedAt = null;
        } else {
            throw new RuntimeException("No pending role change request to approve");
        }
    }

    public void rejectRoleChange() {
        if (this.roleChangeRequested) {
            this.roleChangeRequested = false;
            this.requestedRole = null;
            this.roleChangeRequestedAt = null;
        } else {
            throw new RuntimeException("No pending role change request to reject");
        }
    }

    public boolean hasPendingRoleChangeRequest() {
        return Boolean.TRUE.equals(this.roleChangeRequested) && this.requestedRole != null;
    }

    private boolean isValidRoleChange(Role currentRole, Role newRole) {
        // Only allow changes between USER and OWNER roles
        return (currentRole == Role.USER && newRole == Role.OWNER) ||
                (currentRole == Role.OWNER && newRole == Role.USER);
    }

    // Direct role change (for admin use only)
    public void changeRole(Role newRole) {
        if (this.role != Role.ADMIN && !isValidRoleChange(this.role, newRole)) {
            throw new RuntimeException("Invalid role change from " + this.role + " to " + newRole +
                    ". Only changes between USER and OWNER are allowed.");
        }
        this.role = newRole;
        // Clear any pending requests when direct change is made
        this.roleChangeRequested = false;
        this.requestedRole = null;
        this.roleChangeRequestedAt = null;
    }

    public enum Role {
        USER, OWNER, ADMIN
    }

    // To save user wishlist
    @ManyToMany
    @JoinTable(
            name = "user_saved_rooms",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "room_id")
    )
    private List<Room> savedRooms = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // ====== REQUIRED: UserDetails Methods ======
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return isActive;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return isActive;
    }
}