package com.sanam.roombookingsystem.uploader;

import com.sanam.roombookingsystem.entity.ImageUpload;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.repository.ImageUploadRepository;
import com.sanam.roombookingsystem.service.CloudinaryService;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FileAndImageUploader {

    public static void uploadAndAttachImages(
            Room room,
            List<MultipartFile> files,
            CloudinaryService cloudinaryService,
            ImageUploadRepository imageUploadRepository
    ) throws IOException {

        List<ImageUpload> images = room.getImages();
        if (images == null) {
            images = new ArrayList<>();
            room.setImages(images);
        }

        int nextOrder = images.stream()
                .filter(img -> !Boolean.TRUE.equals(img.getIsDeleted()))
                .mapToInt(img -> img.getImageOrder() != null ? img.getImageOrder() : 0)
                .max().orElse(-1) + 1;

        boolean isFirstImage = images.stream()
                .noneMatch(img -> !Boolean.TRUE.equals(img.getIsDeleted()));

        for (MultipartFile file : files) {
            if (file.isEmpty()) continue;

            Map<String, Object> uploadResult = cloudinaryService.uploadFile(file);
            String url = (String) uploadResult.get("secure_url");
            String publicId = (String) uploadResult.get("public_id");

            ImageUpload img = ImageUpload.builder()
                    .room(room)
                    .imageUrl(url)
                    .publicId(publicId)
                    .imageOrder(nextOrder)
                    .isPrimary(isFirstImage && nextOrder == 0)
                    .isDeleted(false)
                    .createdAt(LocalDateTime.now())
                    .build();

            imageUploadRepository.save(img);
            images.add(img);

            nextOrder++;
        }
    }
}
