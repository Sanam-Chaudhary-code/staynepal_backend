package com.sanam.roombookingsystem.controller.payment;

import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthService;
import com.sanam.roombookingsystem.service.paymentservice.PaymentService;
import jakarta.validation.ValidationException;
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

    @PostMapping("/publish-room/{roomId}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<PaymentResponse> initiateRoomPublishPayment(
            @PathVariable Long roomId,
            @RequestParam(name = "fee", required = false)
            BigDecimal fee,
            @RequestParam(name = "returnUrl")
            @NotBlank
            String returnUrl,
            @RequestParam(name = "listingType", required = false)
            String listingType
    ) throws AccessDeniedException, InterruptedException {

        log.info(
                "Initiating room publish payment. RoomId: {}, Fee: {}, ListingType: {}",
                roomId, fee, listingType
        );

        User owner = authService.getCurrentAuthenticatedUser();

        if (fee == null && listingType == null) {
            throw new ValidationException(
                    "Either listingType or fee must be provided"
            );
        }

        if (fee == null) {
            listingType = listingType.toUpperCase();

            switch (listingType) {
                case "PREMIUM" -> {
                    fee = new BigDecimal("1000.00");
                    log.info("Calculated PREMIUM fee: {}", fee);
                }
                case "NORMAL" -> {
                    fee = new BigDecimal("300.00");
                    log.info("Calculated NORMAL fee: {}", fee);
                }
                default -> throw new ValidationException(
                        "Invalid listingType. Allowed values: NORMAL, PREMIUM"
                );
            }
        } else if (listingType == null) {
            if (fee.compareTo(new BigDecimal("1000.00")) == 0) {
                listingType = "PREMIUM";
            } else if (fee.compareTo(new BigDecimal("300.00")) == 0) {
                listingType = "NORMAL";
            } else {
                throw new ValidationException(
                        "Invalid fee. Allowed values: 300 (NORMAL), 1000 (PREMIUM)"
                );
            }
        } else {
            listingType = listingType.toUpperCase();

            if ("PREMIUM".equals(listingType)
                    && fee.compareTo(new BigDecimal("1000.00")) != 0) {
                throw new ValidationException(
                        "PREMIUM listing must have fee 1000"
                );
            }

            if ("NORMAL".equals(listingType)
                    && fee.compareTo(new BigDecimal("300.00")) != 0) {
                throw new ValidationException(
                        "NORMAL listing must have fee 300"
                );
            }
        }

        log.info(
                "Final payment values → RoomId: {}, Fee: {}, ListingType: {}",
                roomId, fee, listingType
        );

        return ResponseEntity.ok(
                paymentService.initiateRoomPublishPayment(
                        roomId,
                        fee,
                        returnUrl,
                        listingType,
                        owner
                )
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