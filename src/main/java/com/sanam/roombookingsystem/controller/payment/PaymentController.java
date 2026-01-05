package com.sanam.roombookingsystem.controller.payment;

import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthService;
import com.sanam.roombookingsystem.service.paymentservice.PaymentService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.math.BigDecimal;
import java.nio.file.AccessDeniedException;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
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
            @RequestParam String returnUrl
    ) throws InterruptedException {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.initiateBookingPayment(bookingId, returnUrl, user)
        );
    }

    @PostMapping("/listing/{roomId}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<PaymentResponse> initiateListingFeePayment(
            @PathVariable Long roomId,
            @RequestParam BigDecimal fee,
            @RequestParam @NotBlank String returnUrl
    ) throws AccessDeniedException, InterruptedException {
        User owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.initiateListingFeePayment(roomId, fee, returnUrl, owner)
        );
    }

    /* ============================
       KHALTI CALLBACK (Browser Redirect)
       ============================ */

    @GetMapping("/callback")
    public RedirectView paymentCallback(
            @RequestParam String pidx,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String transaction_id) {

        paymentService.verifyAndUpdatePayment(pidx);

        String redirectUrl = frontendUrl + "/payment-result?pidx=" + pidx;
        if ("Completed".equalsIgnoreCase(status)) {
            redirectUrl += "&success=true";
        } else {
            redirectUrl += "&success=false";
        }

        return new RedirectView(redirectUrl);
    }

    /* ============================
       ADMIN ACTIONS
       ============================ */

    @PostMapping("/{paymentId}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> refundPayment(
            @PathVariable Long paymentId
    ) {
        User admin = authService.getCurrentAuthenticatedUser();
        paymentService.refundPayment(paymentId, admin);
        return ResponseEntity.ok().build();
    }
}