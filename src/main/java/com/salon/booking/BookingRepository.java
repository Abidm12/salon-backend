package com.salon.booking;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"service", "staff"})
    List<Booking> findAllByOrderByBookingDateAscBookingTimeAsc();

    @EntityGraph(attributePaths = {"service", "staff"})
    List<Booking> findByStatusOrderByBookingDateAscBookingTimeAsc(BookingStatus status);

    @EntityGraph(attributePaths = {"service", "staff"})
    List<Booking> findByBookingDateOrderByBookingTimeAsc(LocalDate bookingDate);

    @EntityGraph(attributePaths = {"service", "staff"})
    List<Booking> findByStatusAndBookingDateOrderByBookingTimeAsc(BookingStatus status, LocalDate bookingDate);

    /** Used to compute the clash flag for a page of bookings in one query. */
    @EntityGraph(attributePaths = {"service", "staff"})
    List<Booking> findByBookingDateInAndStatus(Collection<LocalDate> dates, BookingStatus status);

    /** Used by the double-booking check for one staff member on one day. */
    @EntityGraph(attributePaths = {"service", "staff"})
    List<Booking> findByStaffIdAndBookingDateAndStatus(Long staffId, LocalDate bookingDate, BookingStatus status);

    boolean existsByCustomerPhoneAndServiceIdAndBookingDateAndBookingTimeAndStatusIn(
            String customerPhone, Long serviceId, LocalDate bookingDate, LocalTime bookingTime,
            Collection<BookingStatus> statuses);

    boolean existsByServiceId(Long serviceId);

    /** Used by the dashboard: bookings with a status in a date range (inclusive), service loaded. */
    @EntityGraph(attributePaths = {"service"})
    List<Booking> findByStatusAndBookingDateBetween(BookingStatus status, LocalDate from, LocalDate to);

    boolean existsByStaffId(Long staffId);

    long countByStatus(BookingStatus status);
}
