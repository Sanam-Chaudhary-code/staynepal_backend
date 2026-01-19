package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // === Authentication & Registration ===
    Optional<User> findByEmail(String email);
    Boolean existsByEmail(String email);
    Boolean existsByPhone(String phone);

    // === Token-based flows ===
    Optional<User> findByVerificationToken(String token);
    Optional<User> findByResetToken(String token);

    // === Role Change System (Admin Panel) ===
    List<User> findByRoleChangeRequestedTrue();

    // === ADMIN SEARCH ===
    @Query("SELECT u FROM User u WHERE " +
            "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "u.phone LIKE CONCAT('%', :q, '%')")
    List<User> searchUsers(@Param("q") String q);

    long countByRole(User.Role role);
    long countByRoleChangeRequestedTrueAndRequestedRole(User.Role requestedRole);
}