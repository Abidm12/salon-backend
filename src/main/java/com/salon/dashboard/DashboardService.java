package com.salon.dashboard;

import com.salon.booking.Booking;
import com.salon.booking.BookingRepository;
import com.salon.booking.BookingStatus;
import com.salon.common.InvalidOperationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Numbers for the admin dashboard. Revenue is the sum of actualAmount over COMPLETED bookings,
 * counted on the booking's date. A completed booking with no amount (marked complete before amounts
 * were recorded) counts as 0. Volumes for one salon are small, so totals are summed in Java.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    static final int MAX_RANGE_DAYS = 366;
    static final int DEFAULT_RANGE_DAYS = 30;
    static final int MAX_TOP_SERVICES = 20;

    public record TodayStats(
            LocalDate date,
            int totalBookings,
            Map<BookingStatus, Long> byStatus,
            long completedBookings,
            BigDecimal revenue
    ) {}

    public record DashboardSummary(
            long pendingCount,
            TodayStats today,
            BigDecimal weekRevenue,
            BigDecimal monthRevenue
    ) {}

    public record DailyRevenue(LocalDate date, int completedBookings, BigDecimal revenue) {}

    public record ServiceStats(Long serviceId, String serviceName, long completedBookings, BigDecimal revenue) {}

    private final BookingRepository bookings;
    private final Clock clock;

    public DashboardService(BookingRepository bookings, Clock clock) {
        this.bookings = bookings;
        this.clock = clock;
    }

    public DashboardSummary summary() {
        LocalDate today = LocalDate.now(clock);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());

        List<Booking> todays = bookings.findByBookingDateOrderByBookingTimeAsc(today);
        Map<BookingStatus, Long> byStatus = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            byStatus.put(status, 0L);
        }
        todays.forEach(b -> byStatus.merge(b.getStatus(), 1L, Long::sum));

        List<Booking> completed = bookings.findByStatusAndBookingDateBetween(
                BookingStatus.COMPLETED,
                weekStart.isBefore(monthStart) ? weekStart : monthStart,
                weekEnd.isAfter(monthEnd) ? weekEnd : monthEnd);

        TodayStats todayStats = new TodayStats(
                today, todays.size(), byStatus, byStatus.get(BookingStatus.COMPLETED),
                revenue(inRange(completed, today, today)));

        return new DashboardSummary(
                bookings.countByStatus(BookingStatus.PENDING),
                todayStats,
                revenue(inRange(completed, weekStart, weekEnd)),
                revenue(inRange(completed, monthStart, monthEnd)));
    }

    /** One row per day from..to (inclusive), including days with no revenue. Defaults to the last 30 days. */
    public List<DailyRevenue> dailyRevenue(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_RANGE_DAYS - 1L);
        validateRange(start, end);

        Map<LocalDate, List<Booking>> byDate = bookings
                .findByStatusAndBookingDateBetween(BookingStatus.COMPLETED, start, end).stream()
                .collect(Collectors.groupingBy(Booking::getBookingDate));

        return start.datesUntil(end.plusDays(1))
                .map(date -> {
                    List<Booking> day = byDate.getOrDefault(date, List.of());
                    return new DailyRevenue(date, day.size(), revenue(day));
                })
                .toList();
    }

    /** Best services by revenue (then by count) over the range. Defaults to the last 30 days, top 5. */
    public List<ServiceStats> topServices(LocalDate from, LocalDate to, Integer limit) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_RANGE_DAYS - 1L);
        validateRange(start, end);
        int max = limit == null ? 5 : Math.min(Math.max(limit, 1), MAX_TOP_SERVICES);

        return bookings.findByStatusAndBookingDateBetween(BookingStatus.COMPLETED, start, end).stream()
                .collect(Collectors.groupingBy(b -> b.getService().getId()))
                .values().stream()
                .map(group -> new ServiceStats(
                        group.get(0).getService().getId(),
                        group.get(0).getService().getName(),
                        group.size(),
                        revenue(group)))
                .sorted(Comparator.comparing(ServiceStats::revenue).reversed()
                        .thenComparing(Comparator.comparingLong(ServiceStats::completedBookings).reversed())
                        .thenComparing(ServiceStats::serviceName))
                .limit(max)
                .toList();
    }

    // ---- helpers ----

    private static void validateRange(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new InvalidOperationException("'to' date must not be before 'from' date");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw new InvalidOperationException("Date range cannot be longer than " + MAX_RANGE_DAYS + " days");
        }
    }

    private static List<Booking> inRange(List<Booking> list, LocalDate from, LocalDate to) {
        return list.stream()
                .filter(b -> !b.getBookingDate().isBefore(from) && !b.getBookingDate().isAfter(to))
                .toList();
    }

    private static BigDecimal revenue(List<Booking> list) {
        return list.stream()
                .map(Booking::getActualAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
