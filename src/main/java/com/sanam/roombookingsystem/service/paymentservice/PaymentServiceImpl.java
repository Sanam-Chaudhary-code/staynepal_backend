package com.sanam.roombookingsystem.service.paymentservice;

import com.sanam.roombookingsystem.dto.payment.PaymentRequest;
import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import com.sanam.roombookingsystem.entity.*;
import com.sanam.roombookingsystem.exception.BusinessException;
import com.sanam.roombookingsystem.exception.PaymentException;
import com.sanam.roombookingsystem.exception.ResourceNotFoundException;
import com.sanam.roombookingsystem.exception.ValidationException;
import com.sanam.roombookingsystem.repository.LocationAccessRepository;
import com.sanam.roombookingsystem.repository.PaymentRepository;
import com.sanam.roombookingsystem.repository.RoomRepository;
import com.sanam.roombookingsystem.service.bookingservice.BookingService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.AccessDeniedException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    // Constants
    private static final String BOOKING_PREFIX = "BOOKING-";
    private static final String ROOM_PUBLISH_PREFIX = "PUBLISH-";
    private static final String LOCATION_UNLOCK_PREFIX = "LOC-UNLOCK-";
    private static final BigDecimal PREMIUM_FEE = new BigDecimal("1000.00");
    private static final BigDecimal NORMAL_FEE = new BigDecimal("300.00");
    private static final BigDecimal LOCATION_UNLOCK_FEE = new BigDecimal("100.00");
    private static final int LOCATION_UNLOCK_DAYS = 7;
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 1000;
    private static final int PAYMENT_EXPIRY_MINUTES = 15;
    private static final DateTimeFormatter ORDER_ID_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    // Configuration
    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Value("${app.backend.url}")
    private String backendUrl;

    @Value("${app.payment.timeout-seconds:30}")
    private int paymentTimeoutSeconds;

    @Value("${app.payment.max-amount:1000000}")
    private BigDecimal maxPaymentAmount;

    @Value("${app.payment.webhook-path:/api/webhooks/khalti}")
    private String webhookPath;

    // Services & Repositories
    private final KhaltiService khaltiService;
    private final BookingService bookingService;
    private final RoomRepository roomRepository;
    private final PaymentRepository paymentRepository;
    private final LocationAccessRepository locationAccessRepository;

    // Atomic counter for unique order IDs within same millisecond
    private final AtomicInteger orderIdCounter = new AtomicInteger(1);

    /* ============================
       MAIN PAYMENT METHODS
       ============================ */

    @Override
    public PaymentResponse initiateBookingPayment(Long bookingId, String returnUrl, User client) {
        log.info("Initiating booking payment for bookingId: {}, userId: {}", bookingId, client.getId());

        try {
            validateUser(client);
            validateReturnUrl(returnUrl);

            Booking booking = bookingService.getBookingEntity(bookingId);
            validateBookingPayment(booking, client);

            // Generate unique order ID
            String orderId = generateUniqueOrderId(BOOKING_PREFIX, bookingId);
            String orderName = String.format("Room Booking: %s | %s to %s",
                    booking.getRoomId().getTitle(),
                    booking.getCheckInDate(),
                    booking.getCheckOutDate()
            );

            // Build payment request
            PaymentRequest request = PaymentRequest.builder()
                    .bookingId(bookingId)
                    .amount(booking.getTotalAmount())
                    .returnUrl(returnUrl)
                    .websiteUrl(frontendUrl)
                    .purchaseOrderId(orderId)
                    .purchaseOrderName(orderName)
                    .customerName(client.getFullName())
                    .customerEmail(client.getEmail())
                    .customerPhone(client.getPhone())
                    .build();

            // Initiate payment with Khalti
            PaymentResponse khaltiResponse = retryPaymentInitiation(() ->
                    khaltiService.initiatePayment(request)
            );

            // Create and save payment record
            Payment payment = createPaymentRecord(
                    khaltiResponse,
                    booking.getTotalAmount(),
                    client,
                    Payment.PaymentType.BOOKING,
                    booking,
                    booking.getRoomId(),
                    orderId,
                    orderName,
                    returnUrl
            );

            log.info("Booking payment initiated successfully. PaymentId: {}, Pidx: {}, Amount: {}",
                    payment.getId(), payment.getGatewayTransactionId(), payment.getAmount());

            return buildPaymentResponse(payment);

        } catch (Exception e) {
            log.error("Failed to initiate booking payment. BookingId: {}, UserId: {}, Error: {}",
                    bookingId, client.getId(), e.getMessage(), e);
            throw new PaymentException("Failed to initiate booking payment: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR, "BOOKING_PAYMENT_INIT_FAILED");
        }
    }

    @Override
    public PaymentResponse initiateRoomPublishPayment(Long roomId, BigDecimal fee, String returnUrl, String listingType, User owner)
            throws AccessDeniedException, InterruptedException {
        log.info("Initiating room publish payment. RoomId: {}, Fee: {}, ListingType: {}, OwnerId: {}",
                roomId, fee, listingType, owner.getId());

        try {
            validateUser(owner);
            validateReturnUrl(returnUrl);
            validatePublishFee(fee, listingType);

            if (!User.Role.OWNER.equals(owner.getRole())) {
                throw new AccessDeniedException("Only owners can publish rooms");
            }

            Room room = roomRepository.findById(roomId)
                    .orElseThrow(() -> ResourceNotFoundException.roomNotFound(roomId));

            validateRoomOwnership(room, owner);
            validateRoomForPublishing(room);

            // Check for existing pending publish payment
            checkDuplicatePublishPayment(room, owner);

            // Generate unique order ID and details
            String orderId = generateUniqueOrderId(ROOM_PUBLISH_PREFIX, roomId);
            String actualListingType = listingType != null ? listingType : (fee.compareTo(PREMIUM_FEE) == 0 ? "PREMIUM" : "NORMAL");
            String orderName = String.format("%s Listing - %s", actualListingType, room.getTitle());

            // Build payment request
            PaymentRequest request = PaymentRequest.builder()
                    .roomId(roomId)
                    .amount(fee)
                    .listingType(actualListingType)
                    .returnUrl(returnUrl)
                    .websiteUrl(frontendUrl)
                    .purchaseOrderId(orderId)
                    .purchaseOrderName(orderName)
                    .customerName(owner.getFullName())
                    .customerEmail(owner.getEmail())
                    .customerPhone(owner.getPhone())
                    .build();

            // Initiate payment with Khalti
            PaymentResponse khaltiResponse = retryPaymentInitiation(() ->
                    khaltiService.initiatePayment(request)
            );

            // Update room status to PENDING_PAYMENT
            room.setListingStatus(Room.ListingStatus.PENDING_PAYMENT);
            room.setUpdatedAt(LocalDateTime.now());
            roomRepository.save(room);

            // Create payment entity
            LocalDateTime now = LocalDateTime.now();
            Payment payment = Payment.builder()
                    .user(owner)
                    .room(room)
                    .amount(fee)
                    .type(Payment.PaymentType.ROOM_PUBLISH) // Using ROOM_PUBLISH type
                    .orderId(orderId)
                    .orderName(orderName)
                    .gatewayTransactionId(khaltiResponse.getPidx())
                    .gatewayPaymentUrl(khaltiResponse.getPaymentUrl())
                    .returnUrl(returnUrl)
                    .webhookUrl(buildWebhookUrl())
                    .status(Payment.PaymentStatus.PENDING)
                    .currency("NPR")
                    .gateway(Payment.PaymentGateway.KHALTI)
                    .createdAt(now)
                    .updatedAt(now)
                    .expiryDate(now.plusMinutes(PAYMENT_EXPIRY_MINUTES))
                    .metadata(Map.of("listingType", actualListingType, "roomId", roomId.toString()))
                    .build();

            paymentRepository.save(payment);

            log.info("Room publish payment initiated successfully. PaymentId: {}, ListingType: {}, Fee: {}",
                    payment.getId(), actualListingType, fee);

            return buildPaymentResponse(payment);

        } catch (AccessDeniedException e) {
            log.warn("Access denied for room publish payment. RoomId: {}, OwnerId: {}",
                    roomId, owner.getId());
            throw new BusinessException(e.getMessage(), HttpStatus.FORBIDDEN, "ROOM_PUBLISH_ACCESS_DENIED");
        } catch (Exception e) {
            log.error("Failed to initiate room publish payment. RoomId: {}, OwnerId: {}, Error: {}",
                    roomId, owner.getId(), e.getMessage(), e);
            throw new PaymentException("Failed to initiate room publish payment: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR, "ROOM_PUBLISH_INIT_FAILED");
        }
    }

    @Override
    public PaymentResponse initiateLocationUnlockPayment(Long roomId, String returnUrl, User user)
            throws InterruptedException {
        log.info("Initiating location unlock payment. RoomId: {}, UserId: {}", roomId, user.getId());

        try {
            validateUser(user);
            validateReturnUrl(returnUrl);

            Room room = roomRepository.findById(roomId)
                    .orElseThrow(() -> ResourceNotFoundException.roomNotFound(roomId));

            // Check if user already has active access
            boolean hasActiveAccess = locationAccessRepository.existsByUserIdAndRoomIdAndAccessEndAfter(
                    user.getId(), roomId, LocalDateTime.now());

            if (hasActiveAccess) {
                throw new BusinessException("User already has active location access",
                        HttpStatus.CONFLICT, "LOCATION_ACCESS_ALREADY_ACTIVE");
            }

            // Generate unique order ID
            String orderId = generateUniqueOrderId(LOCATION_UNLOCK_PREFIX, roomId, user.getId());
            String orderName = String.format("Location Unlock - %s (7 days access)", room.getTitle());

            // Build payment request
            PaymentRequest request = PaymentRequest.builder()
                    .roomId(roomId)
                    .amount(LOCATION_UNLOCK_FEE)
                    .returnUrl(returnUrl)
                    .websiteUrl(frontendUrl)
                    .purchaseOrderId(orderId)
                    .purchaseOrderName(orderName)
                    .customerName(user.getFullName())
                    .customerEmail(user.getEmail())
                    .customerPhone(user.getPhone())
                    .build();

            // Initiate payment with Khalti
            PaymentResponse khaltiResponse = retryPaymentInitiation(() ->
                    khaltiService.initiatePayment(request)
            );

            // Create payment entity
            LocalDateTime now = LocalDateTime.now();
            Payment payment = Payment.builder()
                    .user(user)
                    .room(room)
                    .amount(LOCATION_UNLOCK_FEE)
                    .type(Payment.PaymentType.LOCATION_UNLOCK)
                    .orderId(orderId)
                    .orderName(orderName)
                    .gatewayTransactionId(khaltiResponse.getPidx())
                    .gatewayPaymentUrl(khaltiResponse.getPaymentUrl())
                    .returnUrl(returnUrl)
                    .webhookUrl(buildWebhookUrl())
                    .status(Payment.PaymentStatus.PENDING)
                    .currency("NPR")
                    .gateway(Payment.PaymentGateway.KHALTI)
                    .createdAt(now)
                    .updatedAt(now)
                    .expiryDate(now.plusMinutes(PAYMENT_EXPIRY_MINUTES))
                    .build();

            paymentRepository.save(payment);

            log.info("Location unlock payment initiated successfully. PaymentId: {}, Room: {}",
                    payment.getId(), room.getTitle());

            return buildPaymentResponse(payment);

        } catch (Exception e) {
            log.error("Failed to initiate location unlock payment. RoomId: {}, UserId: {}, Error: {}",
                    roomId, user.getId(), e.getMessage(), e);
            throw new PaymentException("Failed to initiate location unlock payment: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR, "LOCATION_UNLOCK_INIT_FAILED");
        }
    }

    @Override
    public void verifyAndUpdatePayment(String pidx) {
        log.info("Verifying payment with pidx: {}", pidx);

        try {
            Payment payment = paymentRepository.findByGatewayTransactionId(pidx)
                    .orElseThrow(() -> ResourceNotFoundException.paymentNotFound(pidx));

            // Idempotency check - prevent double processing
            if (Payment.PaymentStatus.COMPLETED.equals(payment.getStatus())) {
                log.info("Payment already completed. Pidx: {}, PaymentId: {}", pidx, payment.getId());
                return;
            }

            // Verify with Khalti with retry logic
            boolean isPaid = retryPaymentVerification(() -> khaltiService.verifyPayment(pidx));

            if (isPaid) {
                handleSuccessfulPayment(payment);
                log.info("Payment verified successfully. Pidx: {}, PaymentId: {}, Type: {}",
                        pidx, payment.getId(), payment.getType());
            } else {
                handleFailedPayment(payment, "Payment verification failed via Khalti");
                log.warn("Payment verification failed. Pidx: {}, PaymentId: {}", pidx, payment.getId());
            }

        } catch (Exception e) {
            log.error("Error verifying payment. Pidx: {}, Error: {}", pidx, e.getMessage(), e);
            throw new PaymentException("Failed to verify payment: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_VERIFICATION_FAILED");
        }
    }

    @Override
    public void refundPayment(Long paymentId, User admin) {
        log.info("Processing refund for paymentId: {}, AdminId: {}", paymentId, admin.getId());

        try {
            // Validate admin role
            if (!User.Role.ADMIN.equals(admin.getRole())) {
                throw new AccessDeniedException("Only administrators can process refunds");
            }

            Payment payment = paymentRepository.findById(paymentId)
                    .orElseThrow(() -> ResourceNotFoundException.paymentNotFound(paymentId));

            validateRefundEligibility(payment);

            // Convert amount to paisa (Khalti requirement)
            long amountInPaisa = convertToPaisa(payment.getAmount());

            // Initiate refund with retry logic
            boolean refundSuccess = retryRefund(() ->
                    khaltiService.initiateRefund(
                            payment.getGatewayTransactionId(),
                            amountInPaisa,
                            payment.getUser().getPhone()
                    )
            );

            if (refundSuccess) {
                processRefund(payment, admin);
                log.info("Refund processed successfully. PaymentId: {}, Amount: {}, Admin: {}",
                        paymentId, payment.getAmount(), admin.getEmail());
            } else {
                log.error("Refund failed via payment gateway. PaymentId: {}", paymentId);
                throw new PaymentException("Refund failed via payment gateway",
                        HttpStatus.INTERNAL_SERVER_ERROR, "REFUND_GATEWAY_FAILED");
            }

        } catch (AccessDeniedException e) {
            log.warn("Access denied for refund. PaymentId: {}, UserId: {}", paymentId, admin.getId());
            throw new BusinessException(e.getMessage(), HttpStatus.FORBIDDEN, "REFUND_ACCESS_DENIED");
        } catch (Exception e) {
            log.error("Failed to process refund. PaymentId: {}, Error: {}", paymentId, e.getMessage(), e);
            throw new PaymentException("Failed to process refund: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR, "REFUND_PROCESSING_FAILED");
        }
    }

    /* ============================
       PAYMENT STATUS & MANAGEMENT
       ============================ */

    @Override
    public PaymentResponse getPaymentStatus(Long paymentId, User user) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> ResourceNotFoundException.paymentNotFound(paymentId));

        // Security check - user can only see their own payments (or admin)
        if (!payment.getUser().getId().equals(user.getId()) &&
                !User.Role.ADMIN.equals(user.getRole())) {
            throw new BusinessException("Unauthorized to view this payment",
                    HttpStatus.FORBIDDEN, "PAYMENT_VIEW_UNAUTHORIZED");
        }

        return buildPaymentResponse(payment);
    }

    @Override
    public void cancelPendingPayment(Long paymentId, User user) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> ResourceNotFoundException.paymentNotFound(paymentId));

        if (!payment.getUser().getId().equals(user.getId())) {
            throw new BusinessException("Unauthorized to cancel this payment",
                    HttpStatus.FORBIDDEN, "PAYMENT_CANCEL_UNAUTHORIZED");
        }

        if (!Payment.PaymentStatus.PENDING.equals(payment.getStatus())) {
            throw new BusinessException("Only pending payments can be cancelled",
                    HttpStatus.BAD_REQUEST, "PAYMENT_NOT_PENDING");
        }

        payment.setStatus(Payment.PaymentStatus.CANCELLED);
        payment.setUpdatedAt(LocalDateTime.now());

        // If room publish payment cancelled, revert room status to DRAFT
        if (payment.getRoom() != null && Payment.PaymentType.ROOM_PUBLISH.equals(payment.getType())) {
            Room room = payment.getRoom();
            room.setListingStatus(Room.ListingStatus.DRAFT);
            room.setUpdatedAt(LocalDateTime.now());
            roomRepository.save(room);
        }

        paymentRepository.save(payment);

        log.info("Payment cancelled. PaymentId: {}, UserId: {}", paymentId, user.getId());
    }

    @Override
    public BigDecimal calculateRefundAmount(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> ResourceNotFoundException.paymentNotFound(paymentId));

        if (!Payment.PaymentStatus.COMPLETED.equals(payment.getStatus())) {
            throw new BusinessException("Only completed payments can be refunded",
                    HttpStatus.BAD_REQUEST, "PAYMENT_NOT_COMPLETED");
        }

        // Calculate refund amount with possible deduction for late cancellation
        BigDecimal refundAmount = payment.getAmount();

        if (payment.getBooking() != null && payment.getBooking().getCheckInDate() != null) {
            LocalDate bookingDate = payment.getBooking().getCheckInDate();
            long daysUntilBooking = java.time.temporal.ChronoUnit.DAYS.between(
                    LocalDate.now(), bookingDate);

            // Apply cancellation policy
            if (daysUntilBooking < 2) {
                refundAmount = refundAmount.multiply(new BigDecimal("0.5")); // 50% penalty
            } else if (daysUntilBooking < 7) {
                refundAmount = refundAmount.multiply(new BigDecimal("0.8")); // 20% penalty
            }
        }

        return refundAmount.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Map<String, Object> getRoomListingStatus(Long roomId, User owner) throws AccessDeniedException {
        log.info("Getting listing status for roomId: {}, OwnerId: {}", roomId, owner.getId());

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> ResourceNotFoundException.roomNotFound(roomId));

        validateRoomOwnership(room, owner);

        Map<String, Object> status = new HashMap<>();
        status.put("roomId", room.getId());
        status.put("roomTitle", room.getTitle());
        status.put("listingStatus", room.getListingStatus());
        status.put("paymentRequired", room.getPaymentRequired());
        status.put("isPremium", room.getIsPremium());
        status.put("createdAt", room.getCreatedAt());
        status.put("updatedAt", room.getUpdatedAt());

        // Check for pending payments
        paymentRepository.findByRoomAndUserAndStatus(room, owner, Payment.PaymentStatus.PENDING)
                .ifPresent(pendingPayment -> {
                    status.put("pendingPaymentId", pendingPayment.getId());
                    status.put("pendingPaymentAmount", pendingPayment.getAmount());
                    status.put("pendingPaymentCreated", pendingPayment.getCreatedAt());
                });

        return status;
    }

    /* ============================
       PRIVATE HELPER METHODS
       ============================ */

    private void validateUser(User user) {
        if (user == null) {
            throw new ValidationException("User cannot be null", "USER_NULL");
        }
        if (!user.getIsActive()) {
            throw new BusinessException("User account is inactive", HttpStatus.FORBIDDEN, "USER_INACTIVE");
        }
        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new BusinessException("User account is deleted", HttpStatus.FORBIDDEN, "USER_DELETED");
        }
    }

    private void validateReturnUrl(String returnUrl) {
        if (returnUrl == null || returnUrl.trim().isEmpty()) {
            throw new ValidationException("Return URL is required", "RETURN_URL_REQUIRED");
        }
        if (!returnUrl.startsWith("http://") && !returnUrl.startsWith("https://")) {
            throw new ValidationException("Invalid return URL format", "RETURN_URL_INVALID");
        }
    }

    private void validatePublishFee(BigDecimal fee, String listingType) {
        if (fee == null || fee.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Invalid publish fee amount", "FEE_INVALID");
        }
        if (fee.compareTo(maxPaymentAmount) > 0) {
            throw new ValidationException("Publish fee exceeds maximum allowed amount", "FEE_EXCEEDS_MAX");
        }

        // If listingType is specified, validate against it
        if (listingType != null) {
            if ("PREMIUM".equalsIgnoreCase(listingType) && !fee.equals(PREMIUM_FEE)) {
                throw new ValidationException("Premium listing fee must be NPR 1000", "FEE_INVALID_PREMIUM");
            }
            if ("NORMAL".equalsIgnoreCase(listingType) && !fee.equals(NORMAL_FEE)) {
                throw new ValidationException("Normal listing fee must be NPR 300", "FEE_INVALID_NORMAL");
            }
        } else {
            // If no listingType, fee must be either NORMAL or PREMIUM
            if (!fee.equals(NORMAL_FEE) && !fee.equals(PREMIUM_FEE)) {
                throw new ValidationException("Publish fee must be either NPR 300 (Normal) or NPR 1000 (Premium)",
                        "FEE_INVALID_AMOUNT");
            }
        }
    }

    private void validateRoomOwnership(Room room, User owner) throws AccessDeniedException {
        if (!room.getOwner().getId().equals(owner.getId())) {
            throw new AccessDeniedException("Unauthorized - you don't own this room");
        }
    }

    private void validateRoomForPublishing(Room room) {
        // Check if room is already published
        if (Room.ListingStatus.APPROVED.equals(room.getListingStatus())) {
            throw new BusinessException("Room is already published",
                    HttpStatus.CONFLICT, "ROOM_ALREADY_PUBLISHED");
        }

        // Check if room is in a valid state for publishing
        if (Room.ListingStatus.REJECTED.equals(room.getListingStatus())) {
            throw new BusinessException("Cannot publish a rejected room",
                    HttpStatus.BAD_REQUEST, "ROOM_REJECTED");
        }

        if (Room.ListingStatus.DELETED.equals(room.getListingStatus())) {
            throw new BusinessException("Cannot publish a deleted room",
                    HttpStatus.BAD_REQUEST, "ROOM_DELETED");
        }

        // Check if room has minimum required information
        if (room.getTitle() == null || room.getTitle().trim().isEmpty()) {
            throw new BusinessException("Room title is required for publishing",
                    HttpStatus.BAD_REQUEST, "ROOM_TITLE_REQUIRED");
        }

        if (room.getPricePerMonth() == null || room.getPricePerMonth().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Valid price is required for publishing",
                    HttpStatus.BAD_REQUEST, "ROOM_PRICE_REQUIRED");
        }
    }

    private void checkDuplicatePublishPayment(Room room, User owner) {
        paymentRepository.findByRoomAndUserAndStatus(room, owner, Payment.PaymentStatus.PENDING)
                .ifPresent(existing -> {
                    throw new BusinessException("Room publish payment already initiated",
                            HttpStatus.CONFLICT, "DUPLICATE_PUBLISH_PAYMENT");
                });
    }

    private void validateBookingPayment(Booking booking, User client) {
        // Validate booking belongs to client
        if (!booking.getClientId().getId().equals(client.getId())) {
            throw new BusinessException("Unauthorized booking payment attempt",
                    HttpStatus.FORBIDDEN, "BOOKING_OWNER_MISMATCH");
        }

        // Owner cannot book own room
        if (booking.getRoomId().getOwner().getId().equals(client.getId())) {
            throw new BusinessException("Owner cannot book their own room",
                    HttpStatus.BAD_REQUEST, "OWNER_SELF_BOOKING");
        }

        // Check if already paid
        if (Booking.PaymentStatus.PAID.equals(booking.getPaymentStatus())) {
            throw new BusinessException("Booking already paid",
                    HttpStatus.CONFLICT, "BOOKING_ALREADY_PAID");
        }

        // Check for duplicate pending payments
        paymentRepository.findByBookingAndStatus(booking, Payment.PaymentStatus.PENDING)
                .ifPresent(existing -> {
                    throw new BusinessException("Payment already initiated. Resume existing payment.",
                            HttpStatus.CONFLICT, "DUPLICATE_PAYMENT");
                });
    }

    private void validateRefundEligibility(Payment payment) {
        if (!Payment.PaymentStatus.COMPLETED.equals(payment.getStatus())) {
            throw new BusinessException("Only completed payments can be refunded",
                    HttpStatus.BAD_REQUEST, "PAYMENT_NOT_COMPLETED");
        }

        // CHANGED: Check for ROOM_PUBLISH type instead of LISTING_FEE
        if (Payment.PaymentType.ROOM_PUBLISH.equals(payment.getType())) {
            throw new BusinessException("Room publish payments are non-refundable",
                    HttpStatus.BAD_REQUEST, "ROOM_PUBLISH_NON_REFUNDABLE");
        }

        // Check if refund window is still open (within 7 days)
        if (payment.getPaymentDate() == null) {
            throw new BusinessException("Payment date not found",
                    HttpStatus.BAD_REQUEST, "PAYMENT_DATE_MISSING");
        }

        LocalDateTime refundDeadline = payment.getPaymentDate().plusDays(7);
        if (LocalDateTime.now().isAfter(refundDeadline)) {
            throw new BusinessException("Refund window has expired (7 days from payment)",
                    HttpStatus.BAD_REQUEST, "REFUND_WINDOW_EXPIRED");
        }
    }

    private Payment createPaymentRecord(
            PaymentResponse khaltiResponse,
            BigDecimal amount,
            User user,
            Payment.PaymentType type,
            Booking booking,
            Room room,
            String orderId,
            String orderName,
            String returnUrl) {

        LocalDateTime now = LocalDateTime.now();

        Payment payment = Payment.builder()
                .booking(booking)
                .room(room)
                .user(user)
                .amount(amount)
                .currency("NPR")
                .gateway(Payment.PaymentGateway.KHALTI)
                .gatewayTransactionId(khaltiResponse.getPidx())
                .gatewayPaymentUrl(khaltiResponse.getPaymentUrl())
                .type(type)
                .status(Payment.PaymentStatus.PENDING)
                .orderId(orderId)
                .orderName(orderName)
                .returnUrl(returnUrl)
                .webhookUrl(buildWebhookUrl())
                .createdAt(now)
                .updatedAt(now)
                .expiryDate(now.plusMinutes(PAYMENT_EXPIRY_MINUTES))
                .build();

        return paymentRepository.save(payment);
    }

    private PaymentResponse buildPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .pidx(payment.getGatewayTransactionId())
                .amount(payment.getAmount())
                .status(payment.getStatus().name())
                .paymentUrl(payment.getGatewayPaymentUrl())
                .orderId(payment.getOrderId())
                .orderName(payment.getOrderName())
                .returnUrl(payment.getReturnUrl())
                .webhookUrl(payment.getWebhookUrl())
                .type(payment.getType().name())
                .createdAt(payment.getCreatedAt())
                .expiresAt(payment.getExpiryDate())
                .paymentDate(payment.getPaymentDate())
                .refundDate(payment.getRefundDate())
                .message(getStatusMessage(payment.getStatus()))
                .build();
    }

    private String getStatusMessage(Payment.PaymentStatus status) {
        return switch (status) {
            case PENDING -> "Payment initiated. Redirect to payment URL.";
            case COMPLETED -> "Payment completed successfully.";
            case FAILED -> "Payment failed. Please try again.";
            case CANCELLED -> "Payment cancelled by user.";
            case EXPIRED -> "Payment expired. Please initiate a new payment.";
            case REFUNDED -> "Payment refunded successfully.";
            default -> "Payment status: " + status.name();
        };
    }

    private void handleSuccessfulPayment(Payment payment) {
        payment.setStatus(Payment.PaymentStatus.COMPLETED);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setUpdatedAt(LocalDateTime.now());

        // Handle booking payment
        if (payment.getBooking() != null) {
            Booking booking = payment.getBooking();
            booking.setPaymentStatus(Booking.PaymentStatus.PAID);
            booking.setTransactionId(payment.getGatewayTransactionId());
            booking.setUpdatedAt(LocalDateTime.now());

            if (Booking.BookingStatus.PENDING.equals(booking.getStatus())) {
                booking.setStatus(Booking.BookingStatus.CONFIRMED);
            }
        }

        // Handle room publish payment - UPDATED
        if (payment.getRoom() != null && Payment.PaymentType.ROOM_PUBLISH.equals(payment.getType())) {
            Room room = payment.getRoom();

            // Get listing type from metadata
            String listingType = payment.getMetadata() != null ?
                    payment.getMetadata().get("listingType") : "NORMAL";

            room.setListingStatus(Room.ListingStatus.APPROVED);
            room.setIsPremium("PREMIUM".equalsIgnoreCase(listingType));
            room.setPaymentRequired(false); // Payment completed
            room.setLastVerifiedAt(LocalDateTime.now());
            room.setUpdatedAt(LocalDateTime.now());
            roomRepository.save(room);

            log.info("Room published successfully. RoomId: {}, Title: {}, ListingType: {}",
                    room.getId(), room.getTitle(), listingType);
        }

        // Handle location unlock payment
        if (payment.getRoom() != null && Payment.PaymentType.LOCATION_UNLOCK.equals(payment.getType())) {
            LocationAccess access = LocationAccess.builder()
                    .user(payment.getUser())
                    .room(payment.getRoom())
                    .accessStart(LocalDateTime.now())
                    .accessEnd(LocalDateTime.now().plusDays(LOCATION_UNLOCK_DAYS))
                    .paymentId(payment.getId())
                    .createdAt(LocalDateTime.now())
                    .build();
            locationAccessRepository.save(access);
        }

        paymentRepository.save(payment);
    }

    private void handleFailedPayment(Payment payment, String failureReason) {
        payment.setStatus(Payment.PaymentStatus.FAILED);
        payment.setFailureReason(failureReason);
        payment.setUpdatedAt(LocalDateTime.now());

        // If room publish payment failed, revert room status to DRAFT
        if (payment.getRoom() != null && Payment.PaymentType.ROOM_PUBLISH.equals(payment.getType())) {
            Room room = payment.getRoom();
            room.setListingStatus(Room.ListingStatus.DRAFT);
            room.setUpdatedAt(LocalDateTime.now());
            roomRepository.save(room);
        }

        paymentRepository.save(payment);
    }

    private void processRefund(Payment payment, User admin) {
        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        payment.setRefundDate(LocalDateTime.now());
        payment.setRefundReason("Refund processed by admin: " + admin.getEmail());
        payment.setUpdatedAt(LocalDateTime.now());

        if (payment.getBooking() != null) {
            Booking booking = payment.getBooking();
            booking.setStatus(Booking.BookingStatus.CANCELLED);
            booking.setPaymentStatus(Booking.PaymentStatus.REFUNDED);
            booking.setUpdatedAt(LocalDateTime.now());
        }

        paymentRepository.save(payment);
    }

    private String generateUniqueOrderId(String prefix, Long... ids) {
        StringBuilder orderId = new StringBuilder(prefix);
        for (Long id : ids) {
            orderId.append(id).append("-");
        }
        // Add timestamp with millisecond precision and counter
        String timestamp = LocalDateTime.now().format(ORDER_ID_TIMESTAMP_FORMAT);
        orderId.append(timestamp)
                .append("-")
                .append(String.format("%03d", orderIdCounter.getAndIncrement() % 1000))
                .append(UUID.randomUUID().toString().substring(0, 4));
        return orderId.toString();
    }

    private long convertToPaisa(BigDecimal amount) {
        return amount.multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    private String buildWebhookUrl() {
        return backendUrl + webhookPath;
    }

    /* ============================
       RETRY LOGIC FOR EXTERNAL CALLS
       ============================ */

    private <T> T retryPaymentInitiation(PaymentSupplier<T> supplier) {
        int attempt = 0;
        Exception lastException = null;

        while (attempt < MAX_RETRY_ATTEMPTS) {
            try {
                return supplier.get();
            } catch (Exception e) {
                lastException = e;
                attempt++;
                log.warn("Payment initiation attempt {} failed: {}. Retrying...",
                        attempt, e.getMessage());

                if (attempt < MAX_RETRY_ATTEMPTS) {
                    try {
                        Thread.sleep(RETRY_DELAY_MS * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new PaymentException("Payment initiation interrupted",
                                HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_INIT_INTERRUPTED");
                    }
                }
            }
        }

        log.error("Payment initiation failed after {} attempts: {}", MAX_RETRY_ATTEMPTS, lastException.getMessage());
        throw new PaymentException("Payment initiation failed after " + MAX_RETRY_ATTEMPTS + " attempts: " +
                lastException.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_INIT_RETRY_EXHAUSTED");
    }

    private boolean retryPaymentVerification(PaymentSupplier<Boolean> supplier) {
        int attempt = 0;
        Exception lastException = null;

        while (attempt < MAX_RETRY_ATTEMPTS) {
            try {
                return supplier.get();
            } catch (Exception e) {
                lastException = e;
                attempt++;
                log.warn("Payment verification attempt {} failed: {}. Retrying...",
                        attempt, e.getMessage());

                if (attempt < MAX_RETRY_ATTEMPTS) {
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new PaymentException("Payment verification interrupted",
                                HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_VERIFICATION_INTERRUPTED");
                    }
                }
            }
        }

        log.error("Payment verification failed after {} attempts: {}", MAX_RETRY_ATTEMPTS, lastException.getMessage());
        throw new PaymentException("Payment verification failed after " + MAX_RETRY_ATTEMPTS + " attempts: " +
                lastException.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_VERIFICATION_RETRY_EXHAUSTED");
    }

    private boolean retryRefund(PaymentSupplier<Boolean> supplier) {
        int attempt = 0;
        Exception lastException = null;

        while (attempt < MAX_RETRY_ATTEMPTS) {
            try {
                return supplier.get();
            } catch (Exception e) {
                lastException = e;
                attempt++;
                log.warn("Refund attempt {} failed: {}. Retrying...", attempt, e.getMessage());

                if (attempt < MAX_RETRY_ATTEMPTS) {
                    try {
                        Thread.sleep(RETRY_DELAY_MS * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new PaymentException("Refund process interrupted",
                                HttpStatus.INTERNAL_SERVER_ERROR, "REFUND_PROCESS_INTERRUPTED");
                    }
                }
            }
        }

        log.error("Refund failed after {} attempts: {}", MAX_RETRY_ATTEMPTS, lastException.getMessage());
        throw new PaymentException("Refund failed after " + MAX_RETRY_ATTEMPTS + " attempts: " +
                lastException.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR, "REFUND_RETRY_EXHAUSTED");
    }

    @FunctionalInterface
    private interface PaymentSupplier<T> {
        T get() throws Exception;
    }
}