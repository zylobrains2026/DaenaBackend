package com.daena.backend.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store for pending (unverified) registrations.
 *
 * Nothing is persisted to the database until the user successfully verifies
 * their OTP. If they abandon mid-flow the entry simply expires and is cleaned
 * up — the email is free to be used again on the next attempt.
 */
@Component
public class PendingRegistrationStore {

    private static final long TTL_SECONDS = 10 * 60; // 10 minutes

    public record PendingEntry(
            String firstName,
            String lastName,
            String email,
            String encodedPassword,
            String phoneNumber,
            String otp,
            Instant expiresAt
    ) {
        public boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    private final Map<String, PendingEntry> store = new ConcurrentHashMap<>();

    /** Store or replace a pending registration for the given email. */
    public void put(String email,
                    String firstName,
                    String lastName,
                    String encodedPassword,
                    String phoneNumber,
                    String otp) {
        store.put(email.toLowerCase(), new PendingEntry(
                firstName,
                lastName,
                email.toLowerCase(),
                encodedPassword,
                phoneNumber,
                otp,
                Instant.now().plusSeconds(TTL_SECONDS)
        ));
    }

    /** Retrieve entry — returns null if not found or expired. */
    public PendingEntry get(String email) {
        PendingEntry entry = store.get(email.toLowerCase());
        if (entry == null) return null;
        if (entry.isExpired()) {
            store.remove(email.toLowerCase());
            return null;
        }
        return entry;
    }

    /** Remove entry after successful verification. */
    public void remove(String email) {
        store.remove(email.toLowerCase());
    }

    /** Stale entry exists (even if expired) — used to allow re-send. */
    public boolean exists(String email) {
        return store.containsKey(email.toLowerCase());
    }
}
