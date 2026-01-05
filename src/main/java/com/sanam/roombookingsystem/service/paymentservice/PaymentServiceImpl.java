package com.sanam.roombookingsystem.service.paymentservice;

import com.sanam.roombookingsystem.dto.payment.PaymentRequest;
import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import com.sanam.roombookingsystem.entity.*;
import com.sanam.roombookingsystem.repository.LocationAccessRepository;
import com.sanam.roombookingsystem.repository.PaymentRepository;
import com.sanam.roombookingsystem.repository.RoomRepository;
import com.sanam.roombookingsystem.service.bookingservice.BookingService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.file.AccessDeniedException;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final KhaltiService khaltiService;
    private final BookingService bookingService;
    private final RoomRepository roomRepository;
    private final PaymentRepository paymentRepository;
    private final LocationAccessRepository locationAccessRepository;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Value("${app.backend.url}")
    private String backendUrl;

    private String getFrontendPaymentResultUrl() {
        return frontendUrl + "/payment-result";
    }

    private String getBackendWebhookUrl() {
        return backendUrl + "/api/webhooks/khalti";
    }

    private PaymentRequest.PaymentRequestBuilder commonRequest(BigDecimal amount, String orderId, String orderName, User user) {
        return PaymentRequest.builder()
                .amount(amount)
                .returnUrl(getFrontendPaymentResultUrl())     // User sees result page
                .websiteUrl(getBackendWebhookUrl())           // Khalti calls this silently
                .purchaseOrderId(orderId)
                .purchaseOrderName(orderName)
                .customerName(user.getFullName())
                .customerEmail(user.getEmail())
                .customerPhone(user.getPhone());

    }

    /* ============================
       CLIENT: BOOKING PAYMENT
       ============================ */
    @Override
    public PaymentResponse initiateBookingPayment(Long bookingId, String returnUrl, User client) throws InterruptedException {

        Booking booking = bookingService.getBookingEntity(bookingId);

        // Security: Only the client who created the booking can pay
        if (!booking.getClientId().getId().equals(client.getId())) {
            throw new SecurityException("Unauthorized booking payment attempt");
        }

        // Owner cannot book own room
        if (booking.getRoomId().getOwner().getId().equals(client.getId())) {
            throw new IllegalStateException("Owner cannot book their own room");
        }

        // Already paid
        if (booking.getPaymentStatus() == Booking.PaymentStatus.PAID) {
            throw new IllegalStateException("Booking already paid");
        }

        // Prevent duplicate pending payments
        paymentRepository.findByBookingAndStatus(booking, Payment.PaymentStatus.PENDING)
                .ifPresent(existing -> {
                    throw new IllegalStateException("Payment already initiated. Resume existing payment.");
                });

        // Enhanced, user-friendly purchase order name
        String orderName = String.format("Booking: %s (%s to %s)",
                booking.getRoomId().getTitle(),
                booking.getCheckInDate(),
                booking.getCheckOutDate()
        );

        PaymentRequest request = commonRequest(booking.getTotalAmount(), "BOOKING-" + bookingId, orderName, client)
                .bookingId(bookingId)
                .build();

        PaymentResponse response = khaltiService.initiatePayment(request);

        Payment payment = Payment.builder()
                .booking(booking)
                .user(client)
                .amount(booking.getTotalAmount())
                .gateway(Payment.PaymentGateway.KHALTI)
                .gatewayTransactionId(response.getPidx())
                .gatewayPaymentUrl(response.getPaymentUrl())
                .status(Payment.PaymentStatus.PENDING)
                .build();

        paymentRepository.save(payment);
        return response;
    }

    /* ============================
       OWNER: LISTING FEE PAYMENT
       ============================ */
    @Override
    public PaymentResponse initiateListingFeePayment(Long roomId, BigDecimal fee, String returnUrl, User owner)
            throws AccessDeniedException, InterruptedException {

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));

        if (!room.getOwner().getId().equals(owner.getId())) {
            throw new AccessDeniedException("Unauthorized listing payment");
        }

        PaymentRequest request = commonRequest(fee, "LISTING-FEE-" + roomId,
                "Listing Fee - " + room.getTitle(), owner)
                .roomId(roomId)
                .build();

        PaymentResponse response = khaltiService.initiatePayment(request);

        Payment payment = Payment.builder()
                .room(room)
                .user(owner)
                .amount(fee)
                .gateway(Payment.PaymentGateway.KHALTI)
                .gatewayTransactionId(response.getPidx())
                .gatewayPaymentUrl(response.getPaymentUrl())
                .status(Payment.PaymentStatus.PENDING)
                .build();

        paymentRepository.save(payment);
        return response;
    }

    /* ============================
       USER: LOCATION UNLOCK PAYMENT (Rs 100 for 7 days)
       ============================ */

    @Override
    public PaymentResponse initiateLocationUnlockPayment(Long roomId, String returnUrl, User user) throws InterruptedException{

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found"));

        BigDecimal unlockFee = BigDecimal.valueOf(100);

        PaymentRequest request = commonRequest(unlockFee,
                "LOCATION-UNLOCK-" + roomId + "-" + user.getId(),
                "Unlock location: " + room.getTitle(), user)
                .roomId(roomId)
                .build();

        PaymentResponse response = khaltiService.initiatePayment(request);

        Payment payment = Payment.builder()
                .room(room)
                .user(user)
                .amount(unlockFee)
                .gateway(Payment.PaymentGateway.KHALTI)
                .gatewayTransactionId(response.getPidx())
                .gatewayPaymentUrl(response.getPaymentUrl())
                .status(Payment.PaymentStatus.PENDING)
                .build();

        paymentRepository.save(payment);
        return response;
    }

    /* ============================
       SHARED CALLBACK: VERIFY & UPDATE
       Handles BOTH booking and listing payments
       ============================ */
    @Override
    public void verifyAndUpdatePayment(String pidx) {

        Payment payment = paymentRepository.findByGatewayTransactionId(pidx)
                .orElseThrow(() -> new RuntimeException("Payment not found for pidx: " + pidx));

        // Idempotency — prevent double processing
        if (payment.getStatus() == Payment.PaymentStatus.COMPLETED) {
            return;
        }

        boolean isPaid = khaltiService.verifyPayment(pidx);

        if (isPaid) {
            payment.setStatus(Payment.PaymentStatus.COMPLETED);
            payment.setPaymentDate(LocalDateTime.now());

            // CLIENT BOOKING PAYMENT SUCCESS
            if (payment.getBooking() != null) {
                Booking booking = payment.getBooking();

                booking.setPaymentStatus(Booking.PaymentStatus.PAID);
                booking.setTransactionId(payment.getGatewayTransactionId());

                // Auto-confirm booking on successful payment
                if (booking.getStatus() == Booking.BookingStatus.PENDING) {
                    booking.setStatus(Booking.BookingStatus.CONFIRMED);
                }
            }

            // OWNER LISTING FEE PAYMENT SUCCESS
            if (payment.getRoom() != null) {
                Room room = payment.getRoom();

                room.setListingStatus(Room.ListingStatus.APPROVED);

                // Set premium if Rs 1000 paid
                boolean isPremium = payment.getAmount().compareTo(BigDecimal.valueOf(1000)) == 0;
                room.setIsPremium(isPremium);

                roomRepository.save(room);
            }

            // USER LOCATION UNLOCK PAYMENT SUCCESS (Rs 100)
            if (payment.getRoom() != null && payment.getAmount().compareTo(BigDecimal.valueOf(100)) == 0) {
                LocationAccess access = LocationAccess.builder()
                        .user(payment.getUser())
                        .room(payment.getRoom())
                        .accessStart(LocalDateTime.now())
                        .accessEnd(LocalDateTime.now().plusDays(7))
                        .paymentId(payment.getId())
                        .build();

                locationAccessRepository.save(access);
            }

            paymentRepository.save(payment);
        } else {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            paymentRepository.save(payment);
        }
    }

    /* ============================
       ADMIN REFUND (ONLY BOOKING PAYMENTS)
       ============================ */
    @Override
    public void refundPayment(Long paymentId, User admin) {
        if (admin.getRole() != User.Role.ADMIN) {
            throw new SecurityException("Only admin can refund payments");
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be refunded");
        }

        if (payment.getRoom() != null && payment.getBooking() == null) {
            throw new IllegalStateException("Listing fee payments are non-refundable");
        }

        String pidx = payment.getGatewayTransactionId();
        String mobile = payment.getUser().getPhone(); // Khalti requires user's registered mobile

        Long amountInPaisa = payment.getAmount().multiply(BigDecimal.valueOf(100)).longValueExact();

        boolean refundSuccess = khaltiService.initiateRefund(pidx, amountInPaisa, mobile);

        if (!refundSuccess) {
            throw new RuntimeException("Failed to process refund via Khalti");
        }

        payment.setStatus(Payment.PaymentStatus.REFUNDED);

        if (payment.getBooking() != null) {
            Booking booking = payment.getBooking();
            booking.setStatus(Booking.BookingStatus.CANCELLED);
            booking.setPaymentStatus(Booking.PaymentStatus.REFUNDED);
        }

        paymentRepository.save(payment);
    }
}