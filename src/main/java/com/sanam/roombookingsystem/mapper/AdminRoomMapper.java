package com.sanam.roombookingsystem.mapper;

import com.sanam.roombookingsystem.dto.admin.AdminRoomResponse;
import com.sanam.roombookingsystem.dto.room.RoomResponse;
import com.sanam.roombookingsystem.entity.Room;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminRoomMapper {

    private final RoomMapper roomMapper;

    public AdminRoomResponse toAdminResponse(Room room) {
        if (room == null) {
            return null;
        }

        RoomResponse baseResponse = roomMapper.toResponse(room);

        return AdminRoomResponse.builder()
                .id(room.getId())
                .title(room.getTitle())
                .description(room.getDescription())
                .roomType(baseResponse.getRoomType())
                .pricePerNight(baseResponse.getPricePerNight())
                .pricePerMonth(baseResponse.getPricePerMonth())
                .maxGuests(baseResponse.getMaxGuests())
                .isAvailable(baseResponse.isAvailable())
                .province(room.getProvince())
                .district(room.getDistrict())
                .city(room.getCity())
                .tole(room.getTole())
                .listingStatus(room.getListingStatus().name())
                .adminVerified(room.getAdminVerified())
                .ownerVerified(room.getOwnerVerified())
                .flagCount(room.getFlagCount())
                .isReported(room.isReported())
                .roomRating(room.getRoomRating())
                .totalReviews(room.getTotalReviews())
                .ownerEmail(room.getOwner() != null ? room.getOwner().getEmail() : null)
                .ownerName(room.getOwner() != null ? room.getOwner().getFullName() : null)
                .ownerPhone(room.getOwner() != null ? room.getOwner().getPhone() : null)
                .imageUrls(baseResponse.getImageUrls())
                .createdAt(room.getCreatedAt())
                .updatedAt(room.getUpdatedAt())
                .build();
    }
}