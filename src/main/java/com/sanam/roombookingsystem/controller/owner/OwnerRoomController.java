package com.sanam.roombookingsystem.controller.owner;

import com.sanam.roombookingsystem.dto.room.RoomRequest;
import com.sanam.roombookingsystem.dto.room.RoomResponse;
import com.sanam.roombookingsystem.service.authservice.AuthService; // ← ADD THIS
import com.sanam.roombookingsystem.service.roomservice.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

import static com.sanam.roombookingsystem.util.ValidateImages.validateImages;

@RestController
@RequestMapping("/api/owner/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('OWNER')")
@Log4j2
public class OwnerRoomController {

    private final RoomService roomService;
    private final AuthService authService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RoomResponse> createRoom(
            @Valid @RequestPart("data") RoomRequest request,
            @RequestPart("images") List<MultipartFile> images) throws IOException {

        log.info("Received create room request - title: {}, images: {}",
                request.getTitle(), images != null ? images.size() : 0);

        try {
            validateImages(images);
            var owner = authService.getCurrentAuthenticatedUser();
            log.info("Authenticated owner: {}", owner.getEmail());

            RoomResponse response = roomService.createRoom(request, images, owner);
            log.info("Room created successfully - ID: {}", response.getId());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to create room", e);
            throw e;
        }
    }

    @PutMapping(value = "/{roomId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RoomResponse> updateRoom(
            @PathVariable Long roomId,
            @Valid @RequestPart("data") RoomRequest request,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) throws IOException {

        if (images != null && !images.isEmpty()) {
            validateImages(images);
        }
        var owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(roomService.updateRoom(roomId, request, images, owner.getEmail()));
    }

    @DeleteMapping("/{roomId}/deleted-room")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long roomId) throws IOException {
        var owner = authService.getCurrentAuthenticatedUser();
        roomService.deleteRoom(roomId, owner.getEmail());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/my-rooms")
    public ResponseEntity<List<RoomResponse>> getMyRooms() {
        var owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(roomService.getRoomsByOwner(owner.getEmail()));
    }
}