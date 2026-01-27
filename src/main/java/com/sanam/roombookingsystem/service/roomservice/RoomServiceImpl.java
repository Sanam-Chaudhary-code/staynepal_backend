package com.sanam.roombookingsystem.service.roomservice;

import com.sanam.roombookingsystem.dto.room.RoomFilterRequest;
import com.sanam.roombookingsystem.dto.room.RoomPublicResponse;
import com.sanam.roombookingsystem.dto.room.RoomRequest;
import com.sanam.roombookingsystem.dto.room.RoomResponse;
import com.sanam.roombookingsystem.dto.shared.PagedResponse;
import com.sanam.roombookingsystem.entity.ImageUpload;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.mapper.RoomMapper;
import com.sanam.roombookingsystem.mapper.RoomViewMapper;
import com.sanam.roombookingsystem.repository.ImageUploadRepository;
import com.sanam.roombookingsystem.repository.LocationAccessRepository;
import com.sanam.roombookingsystem.repository.RoomRepository;
import com.sanam.roombookingsystem.service.CloudinaryService;
import com.sanam.roombookingsystem.service.userservice.UserServiceImpl;
import com.sanam.roombookingsystem.specification.RoomSpecification;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

import static com.sanam.roombookingsystem.uploader.FileAndImageUploader.uploadAndAttachImages;

@Service
@RequiredArgsConstructor
@Transactional
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final ImageUploadRepository imageUploadRepository;
    private final RoomMapper roomMapper;
    private final CloudinaryService cloudinaryService;
    private final UserServiceImpl userService;
    private final RoomViewMapper roomViewMapper;
    private final LocationAccessRepository locationAccessRepository;


    @Override
    @Transactional
    public RoomResponse createRoom(RoomRequest request, List<MultipartFile> images, User owner) throws IOException {
        if (owner == null) throw new IllegalArgumentException("Owner not authenticated");
        if (owner.getRole() != User.Role.OWNER) throw new AccessDeniedException("Only OWNER can list rooms");

        User dbOwner = userService.getUserByEmail(owner.getEmail());

        Room room = roomMapper.toEntity(request);
        room.setOwner(dbOwner);
        room.setListingType(request.getListingType() != null ? request.getListingType() : Room.ListingType.NORMAL);
        room.setListingStatus(Room.ListingStatus.PENDING);
        room.setAdminVerified(false);
        room.setRejectionReason(null);
        room.setCreatedAt(LocalDateTime.now());
        room.setUpdatedAt(LocalDateTime.now());

        Room savedRoom = roomRepository.save(room);

        if (images != null && !images.isEmpty()) {
            uploadAndAttachImages(
                    savedRoom,
                    images,
                    cloudinaryService,
                    imageUploadRepository
            );
        }

        return roomMapper.toResponse(savedRoom);
    }

    @Override
    @Transactional
    public RoomResponse updateRoom(Long roomId, RoomRequest request, List<MultipartFile> newImages, String ownerEmail) throws IOException {

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Room not found with id: " + roomId));

        // Security check
        if (!room.getOwner().getEmail().equals(ownerEmail)) {
            throw new AccessDeniedException("You are not the owner of this room");
        }

        roomMapper.updateFromRequest(room, request);

        // Handle images: only if new ones are provided
        if (newImages != null && !newImages.isEmpty()) {
            uploadAndAttachImages(room, newImages, cloudinaryService, imageUploadRepository);
        }

        room.setUpdatedAt(LocalDateTime.now());
        room.setListingStatus(Room.ListingStatus.PENDING);

        if (newImages != null && !newImages.isEmpty()) {
            uploadAndAttachImages(
                    room,
                    newImages,
                    cloudinaryService,
                    imageUploadRepository
            );
        }

        return roomMapper.toResponse(roomRepository.save(room));
    }

    @Override
    @Transactional
    public void deleteRoom(Long roomId, String ownerEmail) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Room not found with id: " + roomId));

        if (!room.getOwner().getEmail().equals(ownerEmail)) {
            throw new AccessDeniedException("You can only delete your own rooms");
        }

        // Cloudinary cleanup
        if (room.getImages() != null && !room.getImages().isEmpty()) {
            for (ImageUpload img : room.getImages()) {
                if (img.getPublicId() != null && !img.getIsDeleted()) {
                    try {
                        cloudinaryService.delete(img.getPublicId());
                    } catch (Exception e) {
                        System.err.println("Failed to delete from Cloudinary: " + img.getPublicId());
                    }
                }
                img.setIsDeleted(true);
                imageUploadRepository.save(img);
            }
        }

        // SOFT DELETE
        room.setDeleted(true);
        room.setDeletedAt(LocalDateTime.now());
        room.setListingStatus(Room.ListingStatus.HIDDEN);
        roomRepository.save(room);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByOwnerId(Long ownerId) {
        return roomRepository.countByOwnerId(ownerId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countPendingByOwner(Long ownerId) {
        return roomRepository.countByOwnerIdAndListingStatus(ownerId, Room.ListingStatus.PENDING);
    }

    @Override
    @Transactional(readOnly = true)
    public long countApprovedByOwner(Long ownerId) {
        return roomRepository.countByOwnerIdAndListingStatus(ownerId, Room.ListingStatus.APPROVED);
    }

    // GET ALL ROOMS OF AN OWNER
    @Transactional(readOnly = true)
    @Override
    public List<RoomResponse> getRoomsByOwner(String email) {
        User owner = userService.getUserByEmail(email);
        return roomRepository.findAllByOwnerId(owner.getId())
                .stream()
                .map(roomMapper::toResponse)
                .toList();
    }

    // Public search
    @Override
    public PagedResponse<RoomPublicResponse> getFilteredPublicRooms(RoomFilterRequest filter, User user) {
        Specification<Room> spec = RoomSpecification.publicFilter(filter);

        Sort sort = switch (filter.getSort() != null ? filter.getSort() : "") {
            case "price_asc" -> Sort.by("pricePerNight").ascending();
            case "price_desc" -> Sort.by("pricePerNight").descending();
            case "oldest" -> Sort.by("createdAt").ascending();
            default -> Sort.by("createdAt").descending();
        };

        Pageable pageable = PageRequest.of(filter.getPage() != null ? filter.getPage() : 0,
                filter.getSize() != null ? filter.getSize() : 12, sort);

        Page<Room> page = roomRepository.findAll(spec, pageable);

        List<RoomPublicResponse> content = page.getContent().stream()
                .map(room -> {
                    boolean unlocked = isLocationUnlocked(room.getId(), user);
                    return roomViewMapper.toPublicResponse(room, unlocked);
                })
                .toList();

        return PagedResponse.<RoomPublicResponse>builder()
                .content(content)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    @Override
    public RoomPublicResponse getPublicRoomById(Long roomId, User user) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Room not found"));

        if (room.getListingStatus() != Room.ListingStatus.APPROVED) {
            throw new AccessDeniedException("Room not approved");
        }

        boolean unlocked = isLocationUnlocked(roomId, user);
        return roomViewMapper.toPublicResponse(room, unlocked);
    }

    private boolean isLocationUnlocked(Long roomId, User user) {
        if (user == null) return false;
        return locationAccessRepository.existsByUserIdAndRoomIdAndAccessEndAfter(user.getId(), roomId, LocalDateTime.now());
    }
}
