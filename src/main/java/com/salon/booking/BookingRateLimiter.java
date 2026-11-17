package com.salon.booking;

import com.salon.common.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory limit on public booking submissions per client (v1 anti-spam).
 * Resets when the app restarts and is per server instance, which is fine for a single-instance deployment.
 */
@Component
public class BookingRateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();
    private final BookingProperties properties;
    private final Clock clock;

    public BookingRateLimiter(BookingProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /** Records one attempt for the key, or throws if the key already used its allowance in the window. */
    public void check(String key) {
        Instant now = clock.instant();
        Instant cutoff = now.minus(Duration.ofMinutes(properties.rateLimitWindowMinutes()));

        Deque<Instant> attempts = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (attempts) {
            while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
                attempts.pollFirst();
            }
            if (attempts.size() >= properties.rateLimitMax()) {
                throw new TooManyRequestsException("Too many booking requests. Please try again in a few minutes.");
            }
            attempts.addLast(now);
        }

        if (hits.size() > CLEANUP_THRESHOLD) {
            hits.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || e.getValue().peekLast().isBefore(cutoff);
                }
            });
        }
    }
}
