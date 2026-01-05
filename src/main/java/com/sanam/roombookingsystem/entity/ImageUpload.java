package com.sanam.roombookingsystem.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@Table(name = "room_images")
@NoArgsConstructor
@AllArgsConstructor
public class ImageUpload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false)
    private String imageUrl;

    @Column(nullable = false)
    private String publicId; // <–– required for Cloudinary delete

    @Column(name = "is_primary")
    private Boolean isPrimary = false;

    @Column(name = "image_order")
    private Integer imageOrder = 0;

    @Column(name = "deleted")
    private Boolean isDeleted = false;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
