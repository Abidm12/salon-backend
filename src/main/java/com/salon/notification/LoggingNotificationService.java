package com.salon.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Stub: only logs the message that would be sent. The phone number is masked in the log. */
@Component
public class LoggingNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    @Override
    public void send(BookingNotification n) {
        log.info("[WhatsApp stub] booking #{} to {}: {}", n.bookingId(), mask(n.customerPhone()), compose(n));
    }

    static String compose(BookingNotification n) {
        String when = n.serviceName() + " on " + n.bookingDate().format(DATE) + " at " + n.bookingTime().format(TIME);
        return switch (n.type()) {
            case RECEIVED -> "Hi " + n.customerName() + ", we received your request for " + when
                    + ". The salon will confirm it shortly.";
            case APPROVED -> "Hi " + n.customerName() + ", your " + when + " is confirmed. See you soon!";
            case REJECTED -> "Hi " + n.customerName() + ", sorry, we could not confirm your " + when + "."
                    + (n.reason() == null || n.reason().isBlank() ? "" : " " + n.reason().trim())
                    + " Please book again for another time.";
        };
    }

    private static String mask(String phone) {
        if (phone == null || phone.length() < 4) {
            return "****";
        }
        return "*".repeat(phone.length() - 4) + phone.substring(phone.length() - 4);
    }
}
