package com.sanam.roombookingsystem.controller.publicroom;

import com.sanam.roombookingsystem.dto.room.RoomFilterRequest;
import com.sanam.roombookingsystem.dto.room.RoomPublicResponse;
import com.sanam.roombookingsystem.dto.shared.PagedResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthService;
import com.sanam.roombookingsystem.service.paymentservice.PaymentService;
import com.sanam.roombookingsystem.service.roomservice.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/public/rooms")
@RequiredArgsConstructor
public class PublicRoomController {

    private final RoomService roomService;
    private final AuthService authService;
    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<PagedResponse<RoomPublicResponse>> getRooms(RoomFilterRequest request) {
        User user = authService.getCurrentAuthenticatedUserOrNull();
        return ResponseEntity.ok(roomService.getFilteredPublicRooms(request, user));
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<RoomPublicResponse> getRoom(@PathVariable Long roomId) {
        User user = authService.getCurrentAuthenticatedUserOrNull();
        return ResponseEntity.ok(roomService.getPublicRoomById(roomId, user));
    }

    @PostMapping("/{roomId}/unlock-location")
    public ResponseEntity<String> unlockLocation(
            @PathVariable Long roomId,
            @RequestParam String returnUrl) throws InterruptedException {
        User user = authService.getCurrentAuthenticatedUser();
        String paymentUrl = paymentService.initiateLocationUnlockPayment(roomId, returnUrl, user)
                .getPaymentUrl();
        return ResponseEntity.ok(paymentUrl);
    }
}