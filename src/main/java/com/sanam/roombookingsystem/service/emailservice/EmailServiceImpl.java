package com.sanam.roombookingsystem.service.emailservice;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    public void sendVerificationEmail(String to, String verificationToken) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Verify you Room Booking Account");
        message.setText("Please click the following link to verify your account: " + "http://localhost:3000/verify?token=" + verificationToken);
        mailSender.send(message);
    }

    public void sendBookingConfirmation(String to, String bookingDetails) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Booking Confirmation - Room Booking");
        message.setText("Your booking has been confirmed.\n\n" + bookingDetails);
        mailSender.send(message);
    }

    public void sendPasswordResetEmail(String to, String resetToken) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Password Reset - Room Booking Account");
        message.setText("Please click the following link to reset your password: " + "http://localhost:3000/reset?token=" + resetToken);
        mailSender.send(message);
    }

    @Override
    public void sendRoomListingSubmittedEmail(String to, String roomTitle) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Your Room Listing Has Been Submitted!");
        message.setText("""
                Dear Owner,

                Your room listing "%s" has been successfully submitted and is now pending approval.

                Once approved (and payment completed if premium), it will be visible to users.

                Thank you for listing with us!

                Best regards,
                StayNepal Team
                """.formatted(roomTitle));
        mailSender.send(message);
    }
}
