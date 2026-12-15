package com.daena.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromEmail;

    /**
     * Send 6-digit OTP for signup verification
     */
    public void sendRegistrationOtp(String toEmail, String firstName, String otp) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Your Daena & Harlande verification code: " + otp);
            message.setText(buildOtpEmailBody(firstName, otp));

            mailSender.send(message);
            log.info("Registration OTP sent to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send registration OTP to {}: {}", toEmail, e.getMessage(), e);
            throw new RuntimeException("Failed to send verification email. Please try again.");
        }
    }

    private String buildOtpEmailBody(String firstName, String otp) {
        return String.format(
            "Dear %s,\n\n" +
            "Thank you for joining Daena & Harlande.\n\n" +
            "Your verification code is:\n\n" +
            "    %s\n\n" +
            "Enter this code on the signup page to complete your registration.\n" +
            "It is valid for 10 minutes.\n\n" +
            "If you did not attempt to create an account, you can safely ignore this email.\n\n" +
            "Best regards,\n" +
            "The Daena & Harlande Team\n\n" +
            "━━━━━━━━━━━━━━━━━━━━\n" +
            "This is an automated email. Please do not reply.",
            firstName, otp
        );
    }

    /**
     * Send welcome email with login credentials to new customers
     */
    public void sendWelcomeEmail(String toEmail, String firstName, String password) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Welcome to Daena & Harlande - Your Account Details");
            message.setText(buildWelcomeEmailBody(firstName, toEmail, password));
            
            mailSender.send(message);
            log.info("Welcome email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}", toEmail, e.getMessage(), e);
            // Don't throw - email failure shouldn't block order creation
        }
    }

    /**
     * Send order confirmation email
     */
    public void sendOrderConfirmationEmail(String toEmail, String firstName, String orderNumber, double totalAmount) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Order Confirmation - " + orderNumber);
            message.setText(buildOrderConfirmationBody(firstName, orderNumber, totalAmount));
            
            mailSender.send(message);
            log.info("Order confirmation email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send order confirmation email to {}: {}", toEmail, e.getMessage(), e);
        }
    }

    private String buildWelcomeEmailBody(String firstName, String email, String password) {
        return String.format(
            "Dear %s,\n\n" +
            "Welcome to Daena & Harlande!\n\n" +
            "Your account has been created successfully. You can now shop online and track your orders.\n\n" +
            "Your Login Credentials:\n" +
            "━━━━━━━━━━━━━━━━━━━━\n" +
            "Email: %s\n" +
            "Password: %s\n" +
            "━━━━━━━━━━━━━━━━━━━━\n\n" +
            "IMPORTANT: For security reasons, we recommend changing your password after your first login.\n\n" +
            "You can log in at: https://daenaharlande.com/login\n\n" +
            "Start shopping and enjoy exclusive member benefits:\n" +
            "• Track your orders\n" +
            "• Manage your wishlist\n" +
            "• Earn tier rewards\n" +
            "• Get exclusive discounts\n\n" +
            "If you have any questions, feel free to contact our support team.\n\n" +
            "Best regards,\n" +
            "The Daena & Harlande Team\n\n" +
            "━━━━━━━━━━━━━━━━━━━━\n" +
            "This is an automated email. Please do not reply to this message.",
            firstName, email, password
        );
    }

    /**
     * Send password reset email with reset link
     */
    public void sendPasswordResetEmail(String toEmail, String firstName, String resetLink) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Reset Your Password — Daena & Harlande");
            message.setText(buildPasswordResetBody(firstName, resetLink));

            mailSender.send(message);
            log.info("Password reset email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send password reset email to {}: {}", toEmail, e.getMessage(), e);
        }
    }

    private String buildPasswordResetBody(String firstName, String resetLink) {
        return String.format(
            "Dear %s,\n\n" +
            "We received a request to reset your Daena & Harlande account password.\n\n" +
            "Click the link below to set a new password:\n\n" +
            "%s\n\n" +
            "This link is valid for 1 hour. After that, you will need to request a new reset link.\n\n" +
            "If you did not request a password reset, please ignore this email — your account remains secure.\n\n" +
            "Best regards,\n" +
            "The Daena & Harlande Team\n\n" +
            "━━━━━━━━━━━━━━━━━━━━\n" +
            "This is an automated email. Please do not reply to this message.",
            firstName, resetLink
        );
    }

    private String buildOrderConfirmationBody(String firstName, String orderNumber, double totalAmount) {
        return String.format(
            "Dear %s,\n\n" +
            "Thank you for your in-store purchase!\n\n" +
            "Order Details:\n" +
            "━━━━━━━━━━━━━━━━━━━━\n" +
            "Order Number: %s\n" +
            "Total Amount: NPR %.2f\n" +
            "Status: Delivered\n" +
            "━━━━━━━━━━━━━━━━━━━━\n\n" +
            "Your order has been completed and you can view it in your account dashboard.\n\n" +
            "Log in to view your order: https://daenaharlande.com/login\n\n" +
            "Thank you for shopping with us!\n\n" +
            "Best regards,\n" +
            "The Daena & Harlande Team",
            firstName, orderNumber, totalAmount
        );
    }
}
