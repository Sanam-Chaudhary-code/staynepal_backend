package com.sanam.roombookingsystem.controller.payment;

import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthService;
import com.sanam.roombookingsystem.service.paymentservice.PaymentService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.math.BigDecimal;
import java.nio.file.AccessDeniedException;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Validated
public class PaymentController {

    private final PaymentService paymentService;
    private final AuthService authService;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    /* ============================
       CLIENT / OWNER PAYMENTS
       ============================ */

    @PreAuthorize("hasAnyRole('USER','OWNER')")
    @PostMapping("/booking/{bookingId}")
    public ResponseEntity<PaymentResponse> initiateBookingPayment(
            @PathVariable Long bookingId,
            @RequestParam @NotBlank String returnUrl
    ) throws InterruptedException {
        log.info("Initiating booking payment for bookingId: {}", bookingId);
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.initiateBookingPayment(bookingId, returnUrl, user)
        );
    }

    // UPDATED: Room publish payment endpoint
    @PostMapping("/publish-room/{roomId}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<PaymentResponse> initiateRoomPublishPayment(
            @PathVariable Long roomId,
            @RequestParam @DecimalMin(value = "1.00") @Digits(integer = 10, fraction = 2) BigDecimal fee,
            @RequestParam @NotBlank String returnUrl,
            @RequestParam(required = false) String listingType // "NORMAL" or "PREMIUM"
    ) throws AccessDeniedException, InterruptedException {
        log.info("Initiating room publish payment. RoomId: {}, Fee: {}, Type: {}", roomId, fee, listingType);
        User owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.initiateRoomPublishPayment(roomId, fee, returnUrl, listingType, owner)
        );
    }

    @PostMapping("/location-unlock/{roomId}")
    @PreAuthorize("hasAnyRole('USER','OWNER')")
    public ResponseEntity<PaymentResponse> initiateLocationUnlockPayment(
            @PathVariable Long roomId,
            @RequestParam @NotBlank String returnUrl
    ) throws InterruptedException {
        log.info("Initiating location unlock payment for roomId: {}", roomId);
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.initiateLocationUnlockPayment(roomId, returnUrl, user)
        );
    }

    /* ============================
       PAYMENT STATUS & MANAGEMENT
       ============================ */

    @GetMapping("/{paymentId}")
    @PreAuthorize("hasAnyRole('USER','OWNER','ADMIN')")
    public ResponseEntity<PaymentResponse> getPaymentStatus(
            @PathVariable Long paymentId
    ) {
        log.info("Getting payment status for paymentId: {}", paymentId);
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.getPaymentStatus(paymentId, user)
        );
    }

    @PostMapping("/{paymentId}/cancel")
    @PreAuthorize("hasAnyRole('USER','OWNER','ADMIN')")
    public ResponseEntity<Void> cancelPendingPayment(
            @PathVariable Long paymentId
    ) {
        log.info("Cancelling pending payment: {}", paymentId);
        User user = authService.getCurrentAuthenticatedUser();
        paymentService.cancelPendingPayment(paymentId, user);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{paymentId}/refund-amount")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BigDecimal> calculateRefundAmount(
            @PathVariable Long paymentId
    ) {
        log.info("Calculating refund amount for paymentId: {}", paymentId);
        return ResponseEntity.ok(paymentService.calculateRefundAmount(paymentId));
    }

    /* ============================
       KHALTI CALLBACK (Browser Redirect)
       ============================ */

    @GetMapping("/callback")
    public RedirectView paymentCallback(
            @RequestParam String pidx,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String transaction_id
    ) {
        log.info("Payment callback received. Pidx: {}, Status: {}", pidx, status);

        try {
            paymentService.verifyAndUpdatePayment(pidx);

            String redirectUrl = frontendUrl + "/payment-result?pidx=" + pidx;
            if ("Completed".equalsIgnoreCase(status)) {
                redirectUrl += "&success=true";
                log.info("Payment completed successfully. Pidx: {}", pidx);
            } else {
                redirectUrl += "&success=false";
                log.warn("Payment failed or incomplete. Pidx: {}, Status: {}", pidx, status);
            }

            return new RedirectView(redirectUrl);

        } catch (Exception e) {
            log.error("Error processing payment callback. Pidx: {}, Error: {}", pidx, e.getMessage(), e);
            String errorUrl = frontendUrl + "/payment-result?pidx=" + pidx + "&success=false&error=" + e.getMessage();
            return new RedirectView(errorUrl);
        }
    }

    /* ============================
       ADMIN ACTIONS
       ============================ */

    @PostMapping("/{paymentId}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> refundPayment(
            @PathVariable Long paymentId,
            @RequestParam(required = false) String refundReason
    ) {
        log.info("Processing refund for paymentId: {}, Reason: {}", paymentId, refundReason);
        User admin = authService.getCurrentAuthenticatedUser();
        paymentService.refundPayment(paymentId, admin);
        return ResponseEntity.ok().build();
    }

    /* ============================
       ROOM LISTING STATUS
       ============================ */

    @GetMapping("/room/{roomId}/listing-status")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<Map<String, Object>> getRoomListingStatus(
            @PathVariable Long roomId
    ) throws AccessDeniedException {
        log.info("Getting listing status for roomId: {}", roomId);
        User owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.getRoomListingStatus(roomId, owner)
        );
    }
}