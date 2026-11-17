package com.salon.booking;

import java.time.DayOfWeek;
import java.util.List;

/** What the booking form needs to build itself: the time dropdown, closed days and how far ahead to allow. */
public record BookingSettingsResponse(
        List<String> slots,
        List<DayOfWeek> closedDays,
        int slotMinutes,
        int maxAdvanceDays
) {
    static BookingSettingsResponse from(BookingProperties p) {
        return new BookingSettingsResponse(
                p.slots().stream().map(Object::toString).toList(),
                p.closedDays().stream().sorted().toList(),
                p.slotMinutes(),
                p.maxAdvanceDays());
    }
}
