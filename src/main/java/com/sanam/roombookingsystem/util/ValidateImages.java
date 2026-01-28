package com.sanam.roombookingsystem.util;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public class ValidateImages {

    public static void validateImages(List<MultipartFile> images) {
        if (images == null || images.isEmpty()) {
            throw new IllegalArgumentException("At least one image is required");
        }

        long validCount = images.stream().filter(img -> !img.isEmpty()).count();
        if (validCount < 1) {
            throw new IllegalArgumentException("At least one valid image is required");
        }
        if (validCount > 4) {
            throw new IllegalArgumentException("Maximum 4 images allowed");
        }

        for (MultipartFile image : images) {
            if (image.isEmpty()) continue;

            String contentType = image.getContentType();
            if (contentType == null || !contentType.startsWith("image/jpeg")) {
                throw new IllegalArgumentException("Only JPEG/JPG images allowed");
            }

            if (image.getSize() > 5 * 1024 * 1024) {
                throw new IllegalArgumentException("Each image must be ≤ 5MB");
            }
        }
    }
}
