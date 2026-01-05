package com.sanam.roombookingsystem.mapper;

import com.sanam.roombookingsystem.dto.room.RoomRequest;
import com.sanam.roombookingsystem.dto.room.RoomResponse;
import com.sanam.roombookingsystem.entity.ImageUpload;
import com.sanam.roombookingsystem.entity.Room;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class RoomMapper {

    public RoomResponse toResponse(Room room) {
        if (room == null) return null;

        return RoomResponse.builder()
                .id(room.getId())
                .listingType(room.getListingType().name())
                .isPremium(room.getIsPremium())
                .listingFee(
                        room.getListingType() == Room.ListingType.PREMIUM
                                ? BigDecimal.valueOf(10) // Premium fee Rs.1000
                                : BigDecimal.valueOf(5)  // Normal fee Rs.300
                )
                .title(room.getTitle())
                .description(room.getDescription())
                .roomType(room.getRoomType() != null ? room.getRoomType().name() : null)
                .pricePerMonth(room.getPricePerMonth())
                .pricePerNight(room.getPricePerNight())
                .availableFrom(room.getAvailableFrom())
                .isAvailable(room.isAvailable())
                .maxGuests(room.getMaxGuests())

                // Location
                .province(room.getProvince())
                .district(room.getDistrict())
                .municipality(room.getMunicipality())
                .city(room.getCity())
                .wardNo(room.getWardNo())
                .tole(room.getTole())
                .exactAddress(room.getExactAddress())
                .latitude(room.getLatitude())
                .longitude(room.getLongitude())
                .nearbyPlaces(room.getNearbyPlaces())

                // Amenities & Rules
                .amenities(room.getAmenities())
                .allowCouples(room.isAllowCouples())
                .allowPets(room.isAllowPets())
                .allowStudents(room.isAllowStudents())
                .allowSmoking(room.isAllowSmoking())
                .allowDrinking(room.isAllowDrinking())
                .curfewTime(room.getCurfewTime())

                // Contact
                .contactPhone(room.getContactPhone())
                .contactEmail(room.getContactEmail())
                .preferredCallTime(room.getPreferredCallTime())

                // Owner
                .ownerName(room.getOwner() != null ? room.getOwner().getFullName() : null)
                .ownerPhone(room.getOwner() != null ? room.getOwner().getPhone() : null)
                .ownerEmail(room.getOwner() != null ? room.getOwner().getEmail() : null)

                // Status
                .listingStatus(room.getListingStatus().name())
                .ownerVerified(room.getOwnerVerified())
                .adminVerified(room.getAdminVerified())
                .roomRating(room.getRoomRating())
                .totalReviews(room.getTotalReviews())

                // Images
                .imageUrls(room.getImages() == null ? List.of() :
                        room.getImages().stream()
                                .filter(img -> !img.getIsDeleted())
                                .sorted((a, b) -> Integer.compare(a.getImageOrder(), b.getImageOrder()))
                                .map(ImageUpload::getImageUrl)
                                .collect(Collectors.toList()))

                .createdAt(room.getCreatedAt())
                .build();
    }

    // CREATE: Request → Entity
    public Room toEntity(RoomRequest request) {
        Room room = new Room();
        updateFromRequest(room, request);
        return room;
    }

    // EDIT FORM: Entity → Request DTO
//    public RoomRequest toRequest(Room room) {
//        return RoomRequest.builder()
//                .title(room.getTitle())
//                .description(room.getDescription())
//                .pricePerMonth(room.getPricePerMonth())
//                .pricePerNight(room.getPricePerNight())
//                .availableFrom(room.getAvailableFrom())
//                .isAvailable(room.isAvailable())
//                .maxGuests(room.getMaxGuests())
//
//                .province(room.getProvince())
//                .district(room.getDistrict())
//                .municipality(room.getMunicipality())
//                .city(room.getCity())
//                .wardNo(room.getWardNo())
//                .tole(room.getTole())
//                .exactAddress(room.getExactAddress())
//                .latitude(room.getLatitude())
//                .longitude(room.getLongitude())
//                .nearbyPlaces(room.getNearbyPlaces())
//
//                .roomType(room.getRoomType() != null ? room.getRoomType() : null)
//                .amenities(room.getAmenities())
//
//                .allowCouples(room.isAllowCouples())
//                .allowPets(room.isAllowPets())
//                .allowStudents(room.isAllowStudents())
//                .allowSmoking(room.isAllowSmoking())
//                .allowDrinking(room.isAllowDrinking())
//                .curfewTime(room.getCurfewTime())
//
//                .contactPhone(room.getContactPhone())
//                .contactEmail(room.getContactEmail())
//                .preferredCallTime(room.getPreferredCallTime())
//                .build();
//    }

    // UPDATE: Patch entity from request
    public void updateFromRequest(Room room, RoomRequest request) {
        Optional.ofNullable(request.getTitle()).ifPresent(room::setTitle);
        if (request.getDescription() != null) room.setDescription(request.getDescription());
        Optional.ofNullable(request.getDescription()).ifPresent(room::setDescription);
        Optional.ofNullable(request.getPricePerMonth()).ifPresent(room::setPricePerMonth);
        Optional.ofNullable(request.getPricePerNight()).ifPresent(room::setPricePerNight);
        Optional.ofNullable(request.getAvailableFrom()).ifPresent(room::setAvailableFrom);
        Optional.ofNullable(request.getMaxGuests()).ifPresent(room::setMaxGuests);

        Optional.ofNullable(request.getIsAvailable()).ifPresentOrElse(
                room::setAvailable,
                () -> room.setAvailable(true)
        );

        Optional.ofNullable(request.getProvince()).ifPresent(room::setProvince);
        Optional.ofNullable(request.getDistrict()).ifPresent(room::setDistrict);
        Optional.ofNullable(request.getMunicipality()).ifPresent(room::setMunicipality);
        Optional.ofNullable(request.getCity()).ifPresent(room::setCity);
        Optional.ofNullable(request.getWardNo()).ifPresent(room::setWardNo);
        Optional.ofNullable(request.getTole()).ifPresent(room::setTole);
        Optional.ofNullable(request.getExactAddress()).ifPresent(room::setExactAddress);
        Optional.ofNullable(request.getLatitude()).ifPresent(room::setLatitude);
        Optional.ofNullable(request.getLongitude()).ifPresent(room::setLongitude);
        Optional.ofNullable(request.getNearbyPlaces()).ifPresent(room::setNearbyPlaces);
        Optional.ofNullable(request.getAmenities()).ifPresent(room::setAmenities);

        Optional.ofNullable(request.getRoomType()).ifPresent(room::setRoomType);

        if (request.getAmenities() != null) room.setAmenities(request.getAmenities());

        Optional.ofNullable(request.getAllowCouples()).ifPresent(room::setAllowCouples);
        Optional.ofNullable(request.getAllowPets()).ifPresent(room::setAllowPets);
        Optional.ofNullable(request.getAllowStudents()).ifPresent(room::setAllowStudents);
        Optional.ofNullable(request.getAllowSmoking()).ifPresent(room::setAllowSmoking);
        Optional.ofNullable(request.getAllowDrinking()).ifPresent(room::setAllowDrinking);
        Optional.ofNullable(request.getUtilityIncluded()).ifPresent(room::setUtilityIncluded);

        Optional.ofNullable(request.getCurfewTime()).ifPresent(room::setCurfewTime);
        Optional.ofNullable(request.getContactPhone()).ifPresent(room::setContactPhone);
        Optional.ofNullable(request.getContactEmail()).ifPresent(room::setContactEmail);
        Optional.ofNullable(request.getPreferredCallTime()).ifPresent(room::setPreferredCallTime);
    }
}