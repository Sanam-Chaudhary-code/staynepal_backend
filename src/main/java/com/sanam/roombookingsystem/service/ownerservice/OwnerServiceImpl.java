package com.sanam.roombookingsystem.service.ownerservice;

import com.sanam.roombookingsystem.dto.owner.DashboardStats;
import com.sanam.roombookingsystem.dto.owner.OwnerRoomResponse;
import com.sanam.roombookingsystem.dto.owner.RoomStatusCount;
import com.sanam.roombookingsystem.entity.ImageUpload;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OwnerServiceImpl implements OwnerService {

    private final RoomRepository roomRepository;

    @Override
    public DashboardStats getOwnerStats(String ownerEmail) {
        List<Room> ownerRooms = roomRepository.findAllByOwnerEmail(ownerEmail); // Auto-excludes deleted

        long totalRooms = ownerRooms.size();

        long approvedRooms = ownerRooms.stream()
                .filter(r -> r.getListingStatus() == Room.ListingStatus.APPROVED)
                .count();

        long pendingRooms = ownerRooms.stream()
                .filter(r -> r.getListingStatus() == Room.ListingStatus.PENDING_PAYMENT)
                .count();

        long rejectedRooms = ownerRooms.stream()
                .filter(r -> r.getListingStatus() == Room.ListingStatus.REJECTED)
                .count();

        long expiredRooms = ownerRooms.stream()
                .filter(r -> r.getListingStatus() == Room.ListingStatus.EXPIRED)
                .count();

        long availableRooms = ownerRooms.stream()
                .filter(r -> r.isAvailable() && r.getListingStatus() == Room.ListingStatus.APPROVED)
                .count();

        long occupiedRooms = ownerRooms.stream()
                .filter(r -> !r.isAvailable() && r.getListingStatus() == Room.ListingStatus.APPROVED)
                .count();

        Map<String, Integer> statusDistribution = ownerRooms.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getListingStatus().name(),
                        Collectors.summingInt(r -> 1)
                ));

        double avgRating = ownerRooms.stream()
                .mapToDouble(r -> r.getRoomRating() != null ? r.getRoomRating().doubleValue() : 0.0)
                .average()
                .orElse(0.0);

        long totalReviews = ownerRooms.stream()
                .mapToLong(Room::getTotalReviews)
                .sum();

        long pendingVerifications = ownerRooms.stream()
                .filter(r -> !r.getAdminVerified() && r.getListingStatus() == Room.ListingStatus.PENDING_PAYMENT)
                .count();

        long attentionNeeded = ownerRooms.stream()
                .filter(this::needsAttention)
                .count();

        return DashboardStats.builder()
                .totalRooms((int) totalRooms)
                .activeRooms((int) approvedRooms)
                .pendingRooms((int) pendingRooms)
                .approvedRooms((int) approvedRooms)
                .rejectedRooms((int) rejectedRooms)
                .availableRooms((int) availableRooms)
                .occupiedRooms((int) occupiedRooms)
                .expiredListings((int) expiredRooms)
                .roomStatusDistribution(statusDistribution)
                .averageRoomRating(Math.round(avgRating * 10.0) / 10.0) // Round to 1 decimal
                .totalReviews((int) totalReviews)
                .pendingVerifications((int) pendingVerifications)
                .roomsNeedingAttention((int) attentionNeeded)
                .monthlyRevenue(BigDecimal.ZERO)
                .totalRevenue(BigDecimal.ZERO)
                .monthlyBookings(0)
                .totalBookings(0)
                .build();
    }

    @Override
    public List<OwnerRoomResponse> getOwnerRooms(String ownerEmail) {
        return roomRepository.findAllByOwnerEmail(ownerEmail)
                .stream()
                .map(this::toOwnerRoomResponse)
                .toList();
    }

    @Override
    public List<RoomStatusCount> getRoomStatusCounts(String ownerEmail) {
        List<Room> rooms = roomRepository.findAllByOwnerEmail(ownerEmail);

        if (rooms.isEmpty()) {
            return List.of();
        }

        int total = rooms.size();

        return rooms.stream()
                .collect(Collectors.groupingBy(Room::getListingStatus, Collectors.counting()))
                .entrySet()
                .stream()
                .map(entry -> {
                    double percentage = (entry.getValue() * 100.0) / total;
                    return RoomStatusCount.builder()
                            .status(entry.getKey().name())
                            .count(entry.getValue().intValue())
                            .percentage(String.format("%.1f%%", percentage))
                            .build();
                })
                .sorted(Comparator.comparingInt(RoomStatusCount::getCount).reversed())
                .toList();
    }

    @Override
    public List<OwnerRoomResponse> getRoomsByStatus(String ownerEmail, Room.ListingStatus status) {
        return roomRepository.findByOwnerEmailAndListingStatus(ownerEmail, status)
                .stream()
                .map(this::toOwnerRoomResponse)
                .toList();
    }

    @Override
    public List<OwnerRoomResponse> getRoomsNeedingAttention(String ownerEmail) {
        return roomRepository.findRoomsNeedingAttention(ownerEmail)
                .stream()
                .map(this::toOwnerRoomResponse)
                .toList();
    }

    @Override
    public List<OwnerRoomResponse> getAvailableRooms(String ownerEmail) {
        return roomRepository.findAvailableRoomsByOwner(ownerEmail)
                .stream()
                .map(this::toOwnerRoomResponse)
                .toList();
    }

    @Override
    public List<OwnerRoomResponse> getOccupiedRooms(String ownerEmail) {
        return roomRepository.findOccupiedRoomsByOwner(ownerEmail)
                .stream()
                .map(this::toOwnerRoomResponse)
                .toList();
    }

    @Override
    public boolean isRoomOwner(Long roomId, String ownerEmail) {
        return roomRepository.existsByIdAndOwnerEmail(roomId, ownerEmail);
    }

    private boolean needsAttention(Room room) {
        return room.getListingStatus() == Room.ListingStatus.PENDING_PAYMENT ||
                room.getListingStatus() == Room.ListingStatus.FLAGGED ||
                room.getFlagCount() > 0 ||
                room.isReported() ||
                !room.getAdminVerified() ||
                (room.getRoomRating() != null && room.getRoomRating().doubleValue() < 2.0);
    }

    private OwnerRoomResponse toOwnerRoomResponse(Room room) {
        List<String> imageUrls = room.getImages() == null ? List.of() :
                room.getImages().stream()
                        .filter(img -> !Boolean.TRUE.equals(img.getIsDeleted()))
                        .sorted(Comparator.comparingInt(ImageUpload::getImageOrder))
                        .map(ImageUpload::getImageUrl)
                        .toList();

        String primaryImageUrl = imageUrls.isEmpty() ? null : imageUrls.get(0);

        return OwnerRoomResponse.builder()
                .id(room.getId())
                .title(room.getTitle())
                .description(room.getDescription())
                .roomType(room.getRoomType())
                .pricePerNight(room.getPricePerNight())
                .pricePerMonth(room.getPricePerMonth())
                .maxGuests(room.getMaxGuests())
                .isAvailable(room.isAvailable())
                .availableFrom(room.getAvailableFrom())
                .province(room.getProvince())
                .district(room.getDistrict())
                .city(room.getCity())
                .tole(room.getTole())
                .listingStatus(room.getListingStatus())
                .adminVerified(room.getAdminVerified())
                .ownerVerified(room.getOwnerVerified())
                .flagCount(room.getFlagCount())
                .isReported(room.isReported())
                .isLocked(room.isLocked())
                .roomRating(room.getRoomRating())
                .totalReviews(room.getTotalReviews())
                .imageUrls(imageUrls)
                .primaryImageUrl(primaryImageUrl)
                .createdAt(room.getCreatedAt())
                .updatedAt(room.getUpdatedAt())
                .lastVerifiedAt(room.getLastVerifiedAt())
                .needsAttention(needsAttention(room))
                .canEdit(!room.isLocked() && room.getListingStatus() != Room.ListingStatus.EXPIRED)
                .canDelete(!room.isLocked())
                .build();
    }
}