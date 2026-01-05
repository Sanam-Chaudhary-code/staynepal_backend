package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.ImageUpload;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImageUploadRepository extends JpaRepository<ImageUpload, Long> {
}
