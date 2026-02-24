package com.sanam.roombookingsystem.service.roomservice;

import com.sanam.roombookingsystem.dto.room.*;
import com.sanam.roombookingsystem.dto.shared.PagedResponse;
import com.sanam.roombookingsystem.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface RoomService {

    // ============ This is only for owner ================
    RoomResponse createRoom(RoomRequest request, List<MultipartFile> images, User owner) throws IOException;

    RoomResponse updateRoom(Long roomId, RoomRequest request, List<MultipartFile> newImages, String owner) throws IOException;

    void deleteRoom(Long roomId, String ownerEmail) throws IOException;

    List<RoomResponse> getRoomsByOwner(String owner);

    long countByOwnerId(Long id);

    long countPendingByOwner(Long id);

    long countApprovedByOwner(Long id);

    // New methods for public views
    PagedResponse<RoomPublicResponse> getFilteredPublicRooms(RoomFilterRequest filterRequest, User user);

    RoomPublicResponse getPublicRoomById(Long roomId, User user);
}
