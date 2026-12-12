package com.salon.booking;

import com.salon.catalog.SalonService;
import com.salon.catalog.SalonServiceRepository;
import com.salon.common.BookingConflictException;
import com.salon.common.DuplicateResourceException;
import com.salon.common.InvalidOperationException;
import com.salon.notification.BookingNotification;
import com.salon.staff.Staff;
import com.salon.staff.StaffRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    // "Now" is fixed at Tuesday 6 Oct 2026, 10:30 IST, so the tests never depend on the real date.
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 6);
    private static final LocalDate TOMORROW = LocalDate.of(2026, 10, 7);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 10, 11);

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private SalonServiceRepository serviceRepository;
    @Mock
    private StaffRepository staffRepository;
    @Mock
    private ApplicationEventPublisher events;

    private BookingProperties properties;
    private BookingService service;
    private SalonService haircut;
    private Staff rahul;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-10-06T05:00:00Z"), ZoneId.of("Asia/Kolkata"));
        properties = new BookingProperties("10:00", "21:00", 30, "Asia/Kolkata", Set.of(DayOfWeek.SUNDAY), 30, 5, 10);
        service = new BookingService(bookingRepository, serviceRepository, staffRepository, properties, clock, events);

        haircut = SalonService.builder().id(1L).name("Haircut").durationMinutes(45)
                .price(new BigDecimal("300.00")).active(true).build();
        rahul = Staff.builder().id(1L).fullName("Rahul Patil").active(true).build();

        lenient().when(serviceRepository.findById(1L)).thenReturn(Optional.of(haircut));
        lenient().when(staffRepository.findById(1L)).thenReturn(Optional.of(rahul));
        lenient().when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ---- slots ----

    @Test
    void slotsRunFromOpeningToTheLastFullSlot() {
        List<LocalTime> slots = properties.slots();

        assertEquals(22, slots.size());
        assertEquals(LocalTime.of(10, 0), slots.get(0));
        assertEquals(LocalTime.of(20, 30), slots.get(slots.size() - 1));
    }

    // ---- public booking ----

    @Test
    void createSavesPendingBookingWithNormalizedPhone() {
        PublicBookingResponse response = service.create(request(TOMORROW, LocalTime.of(17, 0)));

        ArgumentCaptor<Booking> saved = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(saved.capture());
        assertEquals("919876543210", saved.getValue().getCustomerPhone());
        assertEquals("Short layers", saved.getValue().getCustomerNote());
        assertEquals(BookingStatus.PENDING, saved.getValue().getStatus());
        assertEquals(BookingStatus.PENDING, response.status());
        assertTrue(response.message().contains("team will reach out"));

        ArgumentCaptor<BookingNotification> sent = ArgumentCaptor.forClass(BookingNotification.class);
        verify(events).publishEvent(sent.capture());
        assertEquals("Priya Sharma", sent.getValue().customerName());
        assertEquals("919876543210", sent.getValue().customerPhone());
        assertEquals("Haircut", sent.getValue().serviceName());
        assertEquals("Short layers", sent.getValue().customerNote());
    }

    @Test
    void createRejectsPastDate() {
        assertThrows(InvalidOperationException.class,
                () -> service.create(request(LocalDate.of(2026, 10, 5), LocalTime.of(11, 0))));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createRejectsClosedDay() {
        assertThrows(InvalidOperationException.class,
                () -> service.create(request(SUNDAY, LocalTime.of(11, 0))));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createRejectsTimeOffTheSlotGrid() {
        assertThrows(InvalidOperationException.class,
                () -> service.create(request(TOMORROW, LocalTime.of(11, 15))));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createRejectsATimeThatAlreadyPassedToday() {
        assertThrows(InvalidOperationException.class,
                () -> service.create(request(TODAY, LocalTime.of(10, 0))));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createRejectsAnInactiveService() {
        haircut.setActive(false);

        assertThrows(InvalidOperationException.class,
                () -> service.create(request(TOMORROW, LocalTime.of(17, 0))));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createRejectsTheSameRequestSubmittedTwice() {
        when(bookingRepository.existsByCustomerPhoneAndServiceIdAndBookingDateAndBookingTimeAndStatusIn(
                eq("919876543210"), eq(1L), eq(TOMORROW), eq(LocalTime.of(17, 0)), any())).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> service.create(request(TOMORROW, LocalTime.of(17, 0))));
        verify(bookingRepository, never()).save(any());
    }

    // ---- approve ----

    @Test
    void approveWarnsWhenTheStaffMemberIsAlreadyBusy() {
        Booking pending = pending(10L, TOMORROW, LocalTime.of(17, 30));
        Booking existing = approved(20L, TOMORROW, LocalTime.of(17, 0), rahul);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(pending));
        when(bookingRepository.findByStaffIdAndBookingDateAndStatus(1L, TOMORROW, BookingStatus.APPROVED))
                .thenReturn(List.of(existing));

        BookingConflictException ex = assertThrows(BookingConflictException.class,
                () -> service.approve(10L, new ApproveRequest(1L, null)));

        assertTrue(ex.getMessage().contains("Rahul Patil"));
        assertEquals(BookingStatus.PENDING, pending.getStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void approveWithForceGoesAheadDespiteTheClash() {
        Booking pending = pending(10L, TOMORROW, LocalTime.of(17, 30));
        Booking existing = approved(20L, TOMORROW, LocalTime.of(17, 0), rahul);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(pending));
        when(bookingRepository.findByStaffIdAndBookingDateAndStatus(1L, TOMORROW, BookingStatus.APPROVED))
                .thenReturn(List.of(existing));

        service.approve(10L, new ApproveRequest(1L, true));

        assertEquals(BookingStatus.APPROVED, pending.getStatus());
        assertEquals(rahul, pending.getStaff());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void backToBackBookingsDoNotClash() {
        Booking pending = pending(10L, TOMORROW, LocalTime.of(17, 45));
        Booking existing = approved(20L, TOMORROW, LocalTime.of(17, 0), rahul);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(pending));
        when(bookingRepository.findByStaffIdAndBookingDateAndStatus(1L, TOMORROW, BookingStatus.APPROVED))
                .thenReturn(List.of(existing));

        service.approve(10L, new ApproveRequest(1L, null));

        assertEquals(BookingStatus.APPROVED, pending.getStatus());
    }

    @Test
    void approveWithoutStaffSkipsTheClashCheck() {
        Booking pending = pending(10L, TOMORROW, LocalTime.of(17, 30));
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(pending));

        service.approve(10L, null);

        assertEquals(BookingStatus.APPROVED, pending.getStatus());
        assertNull(pending.getStaff());
    }

    @Test
    void onlyAPendingBookingCanBeApproved() {
        Booking alreadyApproved = approved(10L, TOMORROW, LocalTime.of(17, 0), rahul);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(alreadyApproved));

        assertThrows(InvalidOperationException.class, () -> service.approve(10L, null));
    }

    // ---- reject / cancel / complete ----

    @Test
    void rejectStoresTheReasonAsAnInternalNoteWithoutNotifying() {
        Booking pending = pending(10L, TOMORROW, LocalTime.of(17, 0));
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(pending));

        service.reject(10L, new RejectRequest("  5:00 PM is already booked  "));

        assertEquals(BookingStatus.REJECTED, pending.getStatus());
        assertEquals("5:00 PM is already booked", pending.getAdminNote());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void pendingCountComesFromTheRepository() {
        when(bookingRepository.countByStatus(BookingStatus.PENDING)).thenReturn(3L);

        assertEquals(3L, service.pendingCount());
    }

    @Test
    void cancelRecordsWhoCancelled() {
        Booking approved = approved(10L, TOMORROW, LocalTime.of(17, 0), rahul);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(approved));

        service.cancel(10L, new CancelRequest(CancelledBy.CUSTOMER, "Customer called to cancel"));

        assertEquals(BookingStatus.CANCELLED, approved.getStatus());
        assertEquals(CancelledBy.CUSTOMER, approved.getCancelledBy());
    }

    @Test
    void aFinishedBookingCannotBeCancelled() {
        Booking completed = approved(10L, TOMORROW, LocalTime.of(17, 0), rahul);
        completed.setStatus(BookingStatus.COMPLETED);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(completed));

        assertThrows(InvalidOperationException.class,
                () -> service.cancel(10L, new CancelRequest(CancelledBy.ADMIN, null)));
    }

    @Test
    void onlyAnApprovedBookingCanBeCompleted() {
        Booking pending = pending(10L, TOMORROW, LocalTime.of(17, 0));
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(pending));

        assertThrows(InvalidOperationException.class,
                () -> service.complete(10L, new CompleteRequest(new BigDecimal("300.00"))));
        assertNull(pending.getActualAmount());
    }

    @Test
    void completeRecordsTheActualAmount() {
        Booking approved = approved(10L, TOMORROW, LocalTime.of(17, 0), rahul);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(approved));

        BookingResponse response = service.complete(10L, new CompleteRequest(new BigDecimal("250.00")));

        assertEquals(BookingStatus.COMPLETED, approved.getStatus());
        assertEquals(new BigDecimal("250.00"), approved.getActualAmount());
        assertEquals(new BigDecimal("250.00"), response.actualAmount());
    }

    // ---- helpers ----

    private BookingRequest request(LocalDate date, LocalTime time) {
        return new BookingRequest("Priya Sharma", "+91 9876543210", 1L, date, time, " Short layers ", null);
    }

    private Booking pending(long id, LocalDate date, LocalTime time) {
        return Booking.builder().id(id).customerName("Priya Sharma").customerPhone("919876543210")
                .service(haircut).bookingDate(date).bookingTime(time).status(BookingStatus.PENDING).build();
    }

    private Booking approved(long id, LocalDate date, LocalTime time, Staff staff) {
        Booking booking = pending(id, date, time);
        booking.setStatus(BookingStatus.APPROVED);
        booking.setStaff(staff);
        return booking;
    }
}
