package com.sanam.roombookingsystem.util;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public class ValidateImages {

    public static void validateImages(List<MultipartFile> images) {
        if (images == null || images.isEmpty()) {
            throw new IllegalArgumentException("At least one image is required");
        }

        long validImageCount = images.stream()
                .filter(image -> !image.isEmpty())
                .count();

        if (validImageCount < 1) {
            throw new IllegalArgumentException("At least one non-empty image is required");
        }

        if (validImageCount > 4) {
            throw new IllegalArgumentException("Maximum 4 images allowed");
        }

        for (MultipartFile image : images) {
            if (image.isEmpty()) continue;

            String contentType = image.getContentType();
            if (contentType == null || !(contentType.equals("image/jpeg") || contentType.equals("image/jpg"))) {
                throw new IllegalArgumentException("Only .jpeg or .jpg images are allowed. Found: " + contentType);
            }

            if (image.getSize() > 5 * 1024 * 1024) { // 5MB
                throw new IllegalArgumentException("Each image must be ≤ 5MB");
            }
        }
    }
}
