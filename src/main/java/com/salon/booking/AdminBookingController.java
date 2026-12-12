package com.salon.booking;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Admin-only (covered by the /api/admin/** rule in SecurityConfig). */
@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {

    private final BookingService bookingService;

    public AdminBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** Both filters are optional, e.g. ?status=PENDING&date=2026-10-12. Sorted by date, then time. */
    @GetMapping
    public List<BookingResponse> list(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return bookingService.list(status, date);
    }

    /** For the badge in the admin panel: {"pending": 3}. */
    @GetMapping("/pending-count")
    public PendingCountResponse pendingCount() {
        return new PendingCountResponse(bookingService.pendingCount());
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return bookingService.get(id);
    }

    /** Body optional: {"staffId": 1, "force": false}. */
    @PatchMapping("/{id}/approve")
    public BookingResponse approve(@PathVariable Long id,
                                   @Valid @RequestBody(required = false) ApproveRequest request) {
        return bookingService.approve(id, request);
    }

    /** Body optional: {"reason": "5:00 PM is already booked"}. */
    @PatchMapping("/{id}/reject")
    public BookingResponse reject(@PathVariable Long id,
                                  @Valid @RequestBody(required = false) RejectRequest request) {
        return bookingService.reject(id, request);
    }

    @PatchMapping("/{id}/assign-staff")
    public BookingResponse assignStaff(@PathVariable Long id, @Valid @RequestBody AssignStaffRequest request) {
        return bookingService.assignStaff(id, request);
    }

    /** Body: {"actualAmount": 450.00}. The admin panel pre-fills it with the service price. */
    @PatchMapping("/{id}/complete")
    public BookingResponse complete(@PathVariable Long id, @Valid @RequestBody CompleteRequest request) {
        return bookingService.complete(id, request);
    }

    @PatchMapping("/{id}/no-show")
    public BookingResponse noShow(@PathVariable Long id) {
        return bookingService.markNoShow(id);
    }

    /** Body: {"cancelledBy": "CUSTOMER", "reason": "Customer called to cancel"}. */
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, @Valid @RequestBody CancelRequest request) {
        return bookingService.cancel(id, request);
    }
}
