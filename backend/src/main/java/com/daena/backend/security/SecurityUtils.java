package com.daena.backend.security;

import com.daena.backend.entity.User;
import com.daena.backend.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves the authenticated user's UUID from the JWT.
 *
 * The JWT subject is the user's EMAIL (set in JwtTokenProvider.generateToken).
 * Controllers that need a UUID must NOT do UUID.fromString(auth.getName()) —
 * they must call SecurityUtils.resolveUserId(auth) instead.
 */
@Component
public class SecurityUtils {

    private final UserRepository userRepository;

    public SecurityUtils(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Returns the UUID of the currently authenticated user.
     * Looks up the user by email (the JWT subject).
     */
    public UUID resolveUserId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user");
        }
        String email = auth.getName(); // JWT subject = email
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
        return user.getId();
    }

    /**
     * Returns the authenticated user's email from the JWT.
     */
    public static String resolveEmail(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user");
        }
        return auth.getName();
    }
}
