package com.sanam.roombookingsystem.service.emailservice;

public interface EmailService {

    void sendVerificationEmail(String to, String verificationToken);

    void sendBookingConfirmation(String to, String bookingDetails);

    void sendPasswordResetEmail(String to, String resetToken);

    void sendRoomListingSubmittedEmail(String to, String roomTitle);
}
