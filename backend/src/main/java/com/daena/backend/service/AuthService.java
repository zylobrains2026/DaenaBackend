package com.daena.backend.service;

import com.daena.backend.dto.LoginRequest;
import com.daena.backend.dto.LoginResponse;
import com.daena.backend.dto.SendOtpRequest;
import com.daena.backend.entity.PasswordResetToken;
import com.daena.backend.entity.User;
import com.daena.backend.repository.PasswordResetTokenRepository;
import com.daena.backend.repository.UserRepository;
import com.daena.backend.security.JwtTokenProvider;
import com.daena.backend.service.PendingRegistrationStore.PendingEntry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
    @Autowired private EmailService emailService;
    @Autowired private PendingRegistrationStore pendingStore;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    private final SecureRandom secureRandom = new SecureRandom();

    // ── Login ──────────────────────────────────────────────────────────────

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        if (!user.getEnabled()) {
            throw new RuntimeException("Account is disabled");
        }

        return buildResponse(user);
    }

    // ── Step 1: Send OTP (no user created yet) ─────────────────────────────

    public void sendRegistrationOtp(SendOtpRequest request) {
        String email = request.getEmail().toLowerCase();

        // Reject if a fully-verified account already exists
        if (userRepository.findByEmail(email).isPresent()) {
            throw new RuntimeException("An account with this email already exists");
        }

        // Generate a 6-digit OTP
        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));

        // Encode the password now so we store the hash, not the plain text
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        // Overwrite any previous pending entry for this email (allow retry)
        pendingStore.put(
                email,
                request.getFirstName(),
                request.getLastName(),
                encodedPassword,
                request.getPhoneNumber(),
                otp
        );

        // Send OTP email
        emailService.sendRegistrationOtp(email, request.getFirstName(), otp);
    }

    // ── Step 2: Verify OTP → create user → return JWT ─────────────────────

    @Transactional
    public LoginResponse verifyOtpAndRegister(String email, String otp) {
        String normalizedEmail = email.toLowerCase();

        PendingEntry pending = pendingStore.get(normalizedEmail);

        if (pending == null) {
            throw new RuntimeException("OTP expired or not found. Please start the signup process again.");
        }

        if (!pending.otp().equals(otp.trim())) {
            throw new RuntimeException("Incorrect verification code. Please try again.");
        }

        // Double-check no race condition created a duplicate
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new RuntimeException("An account with this email already exists");
        }

        // Create the user NOW — only on successful verification
        User user = new User();
        user.setFirstName(pending.firstName());
        user.setLastName(pending.lastName());
        user.setEmail(normalizedEmail);
        user.setPassword(pending.encodedPassword());
        user.setPhoneNumber(pending.phoneNumber());
        user.setRoles(Set.of(User.Role.CUSTOMER));
        user.setEnabled(true);
        userRepository.save(user);

        // Clean up the pending entry
        pendingStore.remove(normalizedEmail);

        return buildResponse(user);
    }

    // ── Forgot Password ────────────────────────────────────────────────────

    @Transactional
    public void forgotPassword(String email) {
        // Silently succeed even if email not found — prevents user enumeration
        userRepository.findByEmail(email).ifPresent(user -> {
            passwordResetTokenRepository.deleteByUser(user);

            byte[] bytes = new byte[32];
            secureRandom.nextBytes(bytes);
            String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

            PasswordResetToken resetToken = new PasswordResetToken(
                    rawToken,
                    user,
                    LocalDateTime.now().plusHours(1),
                    PasswordResetToken.TokenType.PASSWORD_RESET
            );
            passwordResetTokenRepository.save(resetToken);

            String resetLink = frontendUrl + "/reset-password?token=" + rawToken;
            emailService.sendPasswordResetEmail(user.getEmail(), user.getFirstName(), resetLink);
        });
    }

    // ── Reset Password ─────────────────────────────────────────────────────

    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid or expired reset link"));

        if (resetToken.isUsed()) {
            throw new RuntimeException("This reset link has already been used");
        }

        if (resetToken.isExpired()) {
            throw new RuntimeException("This reset link has expired. Please request a new one");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        passwordResetTokenRepository.deleteByUser(user);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private LoginResponse buildResponse(User user) {
        Set<String> roleNames = user.getRoles().stream()
                .map(Enum::name)
                .collect(Collectors.toSet());

        String token = jwtTokenProvider.generateToken(user.getEmail(), roleNames);

        LoginResponse response = new LoginResponse();
        response.setId(user.getId());
        response.setToken(token);
        response.setType("Bearer");
        response.setEmail(user.getEmail());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setRoles(roleNames);
        return response;
    }
}
