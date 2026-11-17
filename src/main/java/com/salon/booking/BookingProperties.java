package com.salon.booking;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Booking rules from application.yaml (prefix app.booking). Times are plain "HH:mm" strings.
 * Slots start at openTime and repeat every slotMinutes; the last slot must end by closeTime.
 */
@ConfigurationProperties(prefix = "app.booking")
public record BookingProperties(
        @DefaultValue("10:00") String openTime,
        @DefaultValue("21:00") String closeTime,
        @DefaultValue("30") int slotMinutes,
        @DefaultValue("Asia/Kolkata") String timezone,
        Set<DayOfWeek> closedDays,
        @DefaultValue("30") int maxAdvanceDays,
        @DefaultValue("5") int rateLimitMax,
        @DefaultValue("10") int rateLimitWindowMinutes
) {

    /** Fails fast at startup if the configuration is wrong. */
    public BookingProperties {
        closedDays = closedDays == null ? Set.of() : Set.copyOf(closedDays);
        LocalTime open = LocalTime.parse(openTime);
        LocalTime close = LocalTime.parse(closeTime);
        if (!close.isAfter(open)) {
            throw new IllegalArgumentException("app.booking.close-time must be after open-time");
        }
        if (slotMinutes < 5) {
            throw new IllegalArgumentException("app.booking.slot-minutes must be at least 5");
        }
        if (maxAdvanceDays < 1 || rateLimitMax < 1 || rateLimitWindowMinutes < 1) {
            throw new IllegalArgumentException("app.booking limits must be at least 1");
        }
        ZoneId.of(timezone);
    }

    public ZoneId zone() {
        return ZoneId.of(timezone);
    }

    /** All bookable start times, e.g. 10:00, 10:30 ... 20:30 for 10:00-21:00 with 30-minute slots. */
    public List<LocalTime> slots() {
        int start = LocalTime.parse(openTime).toSecondOfDay() / 60;
        int end = LocalTime.parse(closeTime).toSecondOfDay() / 60;
        List<LocalTime> slots = new ArrayList<>();
        for (int minute = start; minute + slotMinutes <= end; minute += slotMinutes) {
            slots.add(LocalTime.ofSecondOfDay(minute * 60L));
        }
        return slots;
    }
}
