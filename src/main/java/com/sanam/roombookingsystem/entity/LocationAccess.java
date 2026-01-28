package com.sanam.roombookingsystem.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "location_access")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LocationAccess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "access_start", nullable = false)
    private LocalDateTime accessStart;

    @Column(name = "access_end", nullable = false)
    private LocalDateTime accessEnd;

    @Column(name = "payment_id")
    private Long paymentId;

    private LocalDateTime createdAt;

    private LocalDateTime refundDate;
}