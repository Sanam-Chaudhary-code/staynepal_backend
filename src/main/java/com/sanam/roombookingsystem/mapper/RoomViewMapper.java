package com.sanam.roombookingsystem.mapper;

import com.sanam.roombookingsystem.dto.room.RoomPublicResponse;
import com.sanam.roombookingsystem.entity.ImageUpload;
import com.sanam.roombookingsystem.entity.Room;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class RoomViewMapper {

    public RoomPublicResponse toPublicResponse(Room room, boolean locationUnlocked) {
        RoomPublicResponse.RoomPublicResponseBuilder builder = RoomPublicResponse.builder()
                .id(room.getId())
                .title(room.getTitle())
                .description(room.getDescription())
                .roomType(room.getRoomType().name())
                .listingType(room.getListingType().name())
                .isPremium(room.getIsPremium())
                .pricePerMonth(room.getPricePerMonth())
                .pricePerNight(room.getPricePerNight())
                .maxGuests(room.getMaxGuests())
                .availableFrom(room.getAvailableFrom())
                .isAvailable(room.isAvailable())
                .amenities(room.getAmenities())
                .imageUrls(room.getImages().stream()
                        .filter(img -> !img.getIsDeleted())
                        .sorted((a, b) -> Integer.compare(a.getImageOrder(), b.getImageOrder()))
                        .map(ImageUpload::getImageUrl)
                        .collect(Collectors.toList()))
                .locationUnlocked(locationUnlocked);

        if (locationUnlocked) {
            builder.province(room.getProvince())
                    .district(room.getDistrict())
                    .municipality(room.getMunicipality())
                    .city(room.getCity())
                    .wardNo(room.getWardNo())
                    .tole(room.getTole())
                    .exactAddress(room.getExactAddress())
                    .latitude(room.getLatitude())
                    .longitude(room.getLongitude())
                    .nearbyPlaces(room.getNearbyPlaces())
                    .contactPhone(room.getContactPhone())
                    .contactEmail(room.getContactEmail())
                    .preferredCallTime(room.getPreferredCallTime());
        }

        return builder.build();
    }
}