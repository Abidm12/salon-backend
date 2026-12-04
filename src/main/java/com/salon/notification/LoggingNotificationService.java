package com.salon.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Local-development fallback, active while app.notification.email.enabled is false (the default).
 * It only logs what would be emailed; the customer's phone number is masked.
 */
@Component
@ConditionalOnProperty(name = "app.notification.email.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    @Override
    public void send(BookingNotification n) {
        log.info("[email disabled] New booking #{} from {} ({}): {} on {} at {}",
                n.bookingId(), n.customerName(), mask(n.customerPhone()), n.serviceName(),
                n.bookingDate().format(DATE), n.bookingTime().format(TIME));
    }

    private static String mask(String phone) {
        if (phone == null || phone.length() < 4) {
            return "****";
        }
        return "*".repeat(phone.length() - 4) + phone.substring(phone.length() - 4);
    }
}
