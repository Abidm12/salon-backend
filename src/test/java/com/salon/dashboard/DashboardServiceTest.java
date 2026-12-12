package com.salon.dashboard;

import com.salon.booking.Booking;
import com.salon.booking.BookingRepository;
import com.salon.booking.BookingStatus;
import com.salon.catalog.SalonService;
import com.salon.common.InvalidOperationException;
import com.salon.dashboard.DashboardService.DailyRevenue;
import com.salon.dashboard.DashboardService.DashboardSummary;
import com.salon.dashboard.DashboardService.ServiceStats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    // "Today" is Wednesday 16 Dec 2026, so the week is Mon 14 - Sun 20 Dec and the month is all of December.
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    @Mock
    private BookingRepository bookingRepository;

    private DashboardService dashboard;
    private SalonService haircut;
    private SalonService facial;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-16T05:00:00Z"), ZoneId.of("Asia/Kolkata"));
        dashboard = new DashboardService(bookingRepository, clock);
        haircut = SalonService.builder().id(1L).name("Haircut").durationMinutes(45)
                .price(new BigDecimal("300.00")).active(true).build();
        facial = SalonService.builder().id(2L).name("Facial").durationMinutes(60)
                .price(new BigDecimal("500.00")).active(true).build();
    }

    // ---- summary ----

    @Test
    void summaryTotalsTodayThisWeekAndThisMonth() {
        when(bookingRepository.countByStatus(BookingStatus.PENDING)).thenReturn(2L);
        when(bookingRepository.findByBookingDateOrderByBookingTimeAsc(TODAY)).thenReturn(List.of(
                booking(1L, haircut, TODAY, BookingStatus.COMPLETED, "300.00"),
                booking(2L, facial, TODAY, BookingStatus.APPROVED, null),
                booking(3L, haircut, TODAY, BookingStatus.PENDING, null)));
        when(bookingRepository.findByStatusAndBookingDateBetween(
                BookingStatus.COMPLETED, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))).thenReturn(List.of(
                booking(1L, haircut, TODAY, BookingStatus.COMPLETED, "300.00"),
                booking(4L, facial, LocalDate.of(2026, 12, 14), BookingStatus.COMPLETED, "200.00"),
                booking(5L, facial, LocalDate.of(2026, 12, 2), BookingStatus.COMPLETED, "500.00")));

        DashboardSummary summary = dashboard.summary();

        assertEquals(2L, summary.pendingCount());
        assertEquals(3, summary.today().totalBookings());
        assertEquals(1L, summary.today().completedBookings());
        assertEquals(1L, summary.today().byStatus().get(BookingStatus.PENDING));
        assertEquals(0L, summary.today().byStatus().get(BookingStatus.CANCELLED));
        assertMoney("300.00", summary.today().revenue());
        assertMoney("500.00", summary.weekRevenue());
        assertMoney("1000.00", summary.monthRevenue());
    }

    @Test
    void aCompletedBookingWithoutAnAmountCountsAsZero() {
        when(bookingRepository.countByStatus(BookingStatus.PENDING)).thenReturn(0L);
        when(bookingRepository.findByBookingDateOrderByBookingTimeAsc(TODAY)).thenReturn(List.of());
        when(bookingRepository.findByStatusAndBookingDateBetween(
                BookingStatus.COMPLETED, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))).thenReturn(List.of(
                booking(1L, haircut, TODAY, BookingStatus.COMPLETED, null),
                booking(2L, haircut, TODAY, BookingStatus.COMPLETED, "300.00")));

        DashboardSummary summary = dashboard.summary();

        assertMoney("300.00", summary.monthRevenue());
    }

    // ---- daily revenue ----

    @Test
    void dailyRevenueHasOneRowPerDayIncludingEmptyDays() {
        LocalDate from = LocalDate.of(2026, 12, 14);
        when(bookingRepository.findByStatusAndBookingDateBetween(BookingStatus.COMPLETED, from, TODAY))
                .thenReturn(List.of(
                        booking(1L, facial, from, BookingStatus.COMPLETED, "200.00"),
                        booking(2L, haircut, TODAY, BookingStatus.COMPLETED, "100.00"),
                        booking(3L, haircut, TODAY, BookingStatus.COMPLETED, "50.00")));

        List<DailyRevenue> rows = dashboard.dailyRevenue(from, TODAY);

        assertEquals(3, rows.size());
        assertEquals(from, rows.get(0).date());
        assertMoney("200.00", rows.get(0).revenue());
        assertEquals(0, rows.get(1).completedBookings());
        assertMoney("0.00", rows.get(1).revenue());
        assertEquals(2, rows.get(2).completedBookings());
        assertMoney("150.00", rows.get(2).revenue());
    }

    @Test
    void dailyRevenueDefaultsToTheLast30DaysEndingToday() {
        LocalDate start = TODAY.minusDays(29);
        when(bookingRepository.findByStatusAndBookingDateBetween(BookingStatus.COMPLETED, start, TODAY))
                .thenReturn(List.of());

        List<DailyRevenue> rows = dashboard.dailyRevenue(null, null);

        assertEquals(30, rows.size());
        assertEquals(start, rows.get(0).date());
        assertEquals(TODAY, rows.get(29).date());
    }

    @Test
    void aRangeEndingBeforeItStartsIsRejected() {
        assertThrows(InvalidOperationException.class,
                () -> dashboard.dailyRevenue(TODAY, TODAY.minusDays(1)));
    }

    @Test
    void aRangeLongerThanAYearIsRejected() {
        assertThrows(InvalidOperationException.class,
                () -> dashboard.dailyRevenue(TODAY.minusDays(400), TODAY));
        assertThrows(InvalidOperationException.class,
                () -> dashboard.topServices(TODAY.minusDays(400), TODAY, null));
    }

    // ---- top services ----

    @Test
    void topServicesAreRankedByRevenueThenCount() {
        LocalDate from = TODAY.minusDays(29);
        when(bookingRepository.findByStatusAndBookingDateBetween(BookingStatus.COMPLETED, from, TODAY))
                .thenReturn(List.of(
                        booking(1L, haircut, TODAY, BookingStatus.COMPLETED, "300.00"),
                        booking(2L, haircut, TODAY, BookingStatus.COMPLETED, "250.00"),
                        booking(3L, facial, TODAY, BookingStatus.COMPLETED, "800.00")));

        List<ServiceStats> top = dashboard.topServices(null, null, null);

        assertEquals(2, top.size());
        assertEquals("Facial", top.get(0).serviceName());
        assertEquals(1L, top.get(0).completedBookings());
        assertMoney("800.00", top.get(0).revenue());
        assertEquals("Haircut", top.get(1).serviceName());
        assertEquals(2L, top.get(1).completedBookings());
        assertMoney("550.00", top.get(1).revenue());
    }

    @Test
    void topServicesRespectsTheLimit() {
        LocalDate from = TODAY.minusDays(29);
        when(bookingRepository.findByStatusAndBookingDateBetween(BookingStatus.COMPLETED, from, TODAY))
                .thenReturn(List.of(
                        booking(1L, haircut, TODAY, BookingStatus.COMPLETED, "300.00"),
                        booking(2L, facial, TODAY, BookingStatus.COMPLETED, "800.00")));

        List<ServiceStats> top = dashboard.topServices(null, null, 1);

        assertEquals(1, top.size());
        assertEquals("Facial", top.get(0).serviceName());
    }

    // ---- helpers ----

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    private static Booking booking(long id, SalonService service, LocalDate date, BookingStatus status, String amount) {
        return Booking.builder().id(id).customerName("Priya Sharma").customerPhone("919876543210")
                .service(service).bookingDate(date).bookingTime(LocalTime.of(11, 0)).status(status)
                .actualAmount(amount == null ? null : new BigDecimal(amount)).build();
    }
}
