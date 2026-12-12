package com.salon.booking;

import com.salon.catalog.SalonService;
import com.salon.catalog.SalonServiceRepository;
import com.salon.common.BookingConflictException;
import com.salon.common.DuplicateResourceException;
import com.salon.common.InvalidOperationException;
import com.salon.common.ResourceNotFoundException;
import com.salon.notification.BookingNotification;
import com.salon.staff.Staff;
import com.salon.staff.StaffRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class BookingService {

    /** Statuses where the booking still holds a slot. */
    private static final List<BookingStatus> ACTIVE = List.of(BookingStatus.PENDING, BookingStatus.APPROVED);
    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    private final BookingRepository bookings;
    private final SalonServiceRepository services;
    private final StaffRepository staffRepository;
    private final BookingProperties properties;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public BookingService(BookingRepository bookings,
                          SalonServiceRepository services,
                          StaffRepository staffRepository,
                          BookingProperties properties,
                          Clock clock,
                          ApplicationEventPublisher events) {
        this.bookings = bookings;
        this.services = services;
        this.staffRepository = staffRepository;
        this.properties = properties;
        this.clock = clock;
        this.events = events;
    }

    // ---- public ----

    public BookingSettingsResponse settings() {
        return BookingSettingsResponse.from(properties);
    }

    @Transactional
    public PublicBookingResponse create(BookingRequest request) {
        SalonService service = services.findById(request.serviceId())
                .orElseThrow(() -> new ResourceNotFoundException("Service " + request.serviceId() + " not found"));
        if (!service.isActive()) {
            throw new InvalidOperationException("This service is not available for booking");
        }
        validateSlot(request.bookingDate(), request.bookingTime());

        String phone = normalizePhone(request.customerPhone());
        if (bookings.existsByCustomerPhoneAndServiceIdAndBookingDateAndBookingTimeAndStatusIn(
                phone, service.getId(), request.bookingDate(), request.bookingTime(), ACTIVE)) {
            throw new DuplicateResourceException("You already have a booking request for this service at this time");
        }

        Booking booking = Booking.builder()
                .customerName(request.customerName().trim())
                .customerPhone(phone)
                .service(service)
                .bookingDate(request.bookingDate())
                .bookingTime(request.bookingTime())
                .customerNote(blankToNull(request.note()))
                .status(BookingStatus.PENDING)
                .build();
        booking = bookings.save(booking);

        events.publishEvent(notification(booking));
        return new PublicBookingResponse(booking.getId(), booking.getStatus(), PublicBookingResponse.RECEIVED_MESSAGE);
    }

    // ---- admin: read ----

    public List<BookingResponse> list(BookingStatus status, LocalDate date) {
        List<Booking> result;
        if (status != null && date != null) {
            result = bookings.findByStatusAndBookingDateOrderByBookingTimeAsc(status, date);
        } else if (status != null) {
            result = bookings.findByStatusOrderByBookingDateAscBookingTimeAsc(status);
        } else if (date != null) {
            result = bookings.findByBookingDateOrderByBookingTimeAsc(date);
        } else {
            result = bookings.findAllByOrderByBookingDateAscBookingTimeAsc();
        }
        return toResponses(result);
    }

    public BookingResponse get(Long id) {
        return toResponse(find(id));
    }

    /** Number of requests waiting for the admin, for the badge in the admin panel. */
    public long pendingCount() {
        return bookings.countByStatus(BookingStatus.PENDING);
    }

    // ---- admin: actions ----

    /** Pending -> Approved. Optionally assigns staff; warns (409) if that staff member is already busy. */
    @Transactional
    public BookingResponse approve(Long id, ApproveRequest request) {
        Booking booking = find(id);
        requireStatus(booking, "approve", BookingStatus.PENDING);

        Staff staff = request != null && request.staffId() != null
                ? findActiveStaff(request.staffId())
                : booking.getStaff();
        boolean force = request != null && Boolean.TRUE.equals(request.force());
        if (staff != null && !force) {
            checkStaffFree(booking, staff);
        }

        booking.setStaff(staff);
        booking.setStatus(BookingStatus.APPROVED);
        bookings.save(booking);

        return toResponse(booking);
    }

    /** Pending -> Rejected. The reason is saved as an internal note; the team calls the customer. */
    @Transactional
    public BookingResponse reject(Long id, RejectRequest request) {
        Booking booking = find(id);
        requireStatus(booking, "reject", BookingStatus.PENDING);

        String reason = request == null ? null : blankToNull(request.reason());
        booking.setStatus(BookingStatus.REJECTED);
        booking.setAdminNote(reason);
        bookings.save(booking);

        return toResponse(booking);
    }

    /** Assign or change the staff member on a Pending or Approved booking. */
    @Transactional
    public BookingResponse assignStaff(Long id, AssignStaffRequest request) {
        Booking booking = find(id);
        requireStatus(booking, "assign staff to", BookingStatus.PENDING, BookingStatus.APPROVED);

        Staff staff = findActiveStaff(request.staffId());
        boolean force = Boolean.TRUE.equals(request.force());
        if (booking.getStatus() == BookingStatus.APPROVED && !force) {
            checkStaffFree(booking, staff);
        }

        booking.setStaff(staff);
        bookings.save(booking);
        return toResponse(booking);
    }

    /** Approved -> Completed. Records what the customer actually paid, which feeds the dashboard revenue. */
    @Transactional
    public BookingResponse complete(Long id, CompleteRequest request) {
        Booking booking = find(id);
        requireStatus(booking, "complete", BookingStatus.APPROVED);

        booking.setStatus(BookingStatus.COMPLETED);
        booking.setActualAmount(request.actualAmount());
        bookings.save(booking);
        return toResponse(booking);
    }

    @Transactional
    public BookingResponse markNoShow(Long id) {
        return moveTo(id, "mark as no-show", BookingStatus.NO_SHOW, BookingStatus.APPROVED);
    }

    /** Pending or Approved -> Cancelled, recording who cancelled and why. */
    @Transactional
    public BookingResponse cancel(Long id, CancelRequest request) {
        Booking booking = find(id);
        requireStatus(booking, "cancel", BookingStatus.PENDING, BookingStatus.APPROVED);

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledBy(request.cancelledBy());
        booking.setAdminNote(blankToNull(request.reason()));
        bookings.save(booking);
        return toResponse(booking);
    }

    // ---- helpers ----

    private BookingResponse moveTo(Long id, String action, BookingStatus target, BookingStatus... allowedFrom) {
        Booking booking = find(id);
        requireStatus(booking, action, allowedFrom);
        booking.setStatus(target);
        bookings.save(booking);
        return toResponse(booking);
    }

    private Booking find(Long id) {
        return bookings.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + id + " not found"));
    }

    private Staff findActiveStaff(Long staffId) {
        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member " + staffId + " not found"));
        if (!staff.isActive()) {
            throw new InvalidOperationException(staff.getFullName() + " is inactive and cannot be assigned");
        }
        return staff;
    }

    private static void requireStatus(Booking booking, String action, BookingStatus... allowed) {
        if (!Arrays.asList(allowed).contains(booking.getStatus())) {
            throw new InvalidOperationException("Cannot " + action + " a booking that is " + booking.getStatus());
        }
    }

    private void validateSlot(LocalDate date, LocalTime time) {
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new InvalidOperationException("Booking date cannot be in the past");
        }
        if (date.isAfter(today.plusDays(properties.maxAdvanceDays()))) {
            throw new InvalidOperationException(
                    "Bookings can be made up to " + properties.maxAdvanceDays() + " days ahead");
        }
        if (properties.closedDays().contains(date.getDayOfWeek())) {
            throw new InvalidOperationException("The salon is closed on that day");
        }
        if (!properties.slots().contains(time)) {
            throw new InvalidOperationException("Please choose one of the available time slots");
        }
        if (date.equals(today) && !time.isAfter(LocalTime.now(clock))) {
            throw new InvalidOperationException("That time has already passed today");
        }
    }

    /** Throws a 409 listing the staff member's approved bookings that overlap this one. */
    private void checkStaffFree(Booking booking, Staff staff) {
        List<Booking> clashes = bookings
                .findByStaffIdAndBookingDateAndStatus(staff.getId(), booking.getBookingDate(), BookingStatus.APPROVED)
                .stream()
                .filter(other -> !other.getId().equals(booking.getId()) && overlaps(booking, other))
                .toList();
        if (clashes.isEmpty()) {
            return;
        }
        String details = clashes.stream()
                .map(c -> c.getService().getName() + " " + c.getBookingTime().format(HOUR_MINUTE) + "-"
                        + end(c).toLocalTime().format(HOUR_MINUTE) + " (booking #" + c.getId() + ")")
                .collect(Collectors.joining(", "));
        throw new BookingConflictException(staff.getFullName()
                + " already has an approved booking that overlaps: " + details
                + ". Send force=true to proceed anyway.");
    }

    private List<BookingResponse> toResponses(List<Booking> list) {
        Set<LocalDate> dates = list.stream()
                .filter(b -> ACTIVE.contains(b.getStatus()))
                .map(Booking::getBookingDate)
                .collect(Collectors.toSet());
        Map<LocalDate, List<Booking>> approvedByDate = dates.isEmpty()
                ? Map.of()
                : bookings.findByBookingDateInAndStatus(dates, BookingStatus.APPROVED).stream()
                        .collect(Collectors.groupingBy(Booking::getBookingDate));

        return list.stream()
                .map(b -> BookingResponse.from(b, ACTIVE.contains(b.getStatus())
                        ? clashCount(b, approvedByDate.getOrDefault(b.getBookingDate(), List.of()))
                        : 0))
                .toList();
    }

    private BookingResponse toResponse(Booking booking) {
        return toResponses(List.of(booking)).get(0);
    }

    private static int clashCount(Booking booking, List<Booking> approvedThatDay) {
        return (int) approvedThatDay.stream()
                .filter(other -> !other.getId().equals(booking.getId()))
                .filter(other -> booking.getStaff() == null
                        || (other.getStaff() != null && other.getStaff().getId().equals(booking.getStaff().getId())))
                .filter(other -> overlaps(booking, other))
                .count();
    }

    private static LocalDateTime start(Booking b) {
        return LocalDateTime.of(b.getBookingDate(), b.getBookingTime());
    }

    private static LocalDateTime end(Booking b) {
        return start(b).plusMinutes(b.getService().getDurationMinutes());
    }

    /** Back-to-back bookings (one ends exactly when the next starts) do not overlap. */
    private static boolean overlaps(Booking a, Booking b) {
        return start(a).isBefore(end(b)) && start(b).isBefore(end(a));
    }

    private static BookingNotification notification(Booking b) {
        return new BookingNotification(b.getId(), b.getCustomerName(), b.getCustomerPhone(),
                b.getService().getName(), b.getBookingDate(), b.getBookingTime(), b.getCustomerNote());
    }

    /** Keeps the last 10 digits and adds the country code: "+91 98765-43210" becomes "919876543210". */
    static String normalizePhone(String phone) {
        String digits = phone.replaceAll("\\D", "");
        return "91" + digits.substring(digits.length() - 10);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
