package com.sanam.roombookingsystem.service.paymentservice;

import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import com.sanam.roombookingsystem.entity.User;

import java.math.BigDecimal;
import java.nio.file.AccessDeniedException;
import java.util.Map;

public interface PaymentService {

    PaymentResponse initiateBookingPayment(Long bookingId, String returnUrl, User client) throws InterruptedException;

    // UPDATED: Changed from listing fee to room publish payment
    PaymentResponse initiateRoomPublishPayment(Long roomId, BigDecimal fee, String returnUrl, String listingType, User owner)
            throws AccessDeniedException, InterruptedException;

    PaymentResponse initiateLocationUnlockPayment(Long roomId, String returnUrl, User user) throws InterruptedException;

    void verifyAndUpdatePayment(String pidx);

    void refundPayment(Long paymentId, User admin);

    PaymentResponse getPaymentStatus(Long paymentId, User user);

    void cancelPendingPayment(Long paymentId, User user);

    BigDecimal calculateRefundAmount(Long paymentId);

    // NEW: Get room listing status
    Map<String, Object> getRoomListingStatus(Long roomId, User owner) throws AccessDeniedException;
}