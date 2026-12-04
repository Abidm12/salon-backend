package com.salon.notification;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Emails the salon whenever a new booking request arrives. Active when app.notification.email.enabled=true. */
@Component
@ConditionalOnProperty(name = "app.notification.email.enabled", havingValue = "true")
public class EmailNotificationService implements NotificationService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final JavaMailSender mailSender;
    private final String from;
    private final String to;

    public EmailNotificationService(JavaMailSender mailSender,
                                    @Value("${app.notification.email.from:}") String from,
                                    @Value("${app.notification.email.to:}") String to) {
        this.mailSender = mailSender;
        this.from = from;
        this.to = to;
    }

    @PostConstruct
    void requireRecipient() {
        if (to == null || to.isBlank()) {
            throw new IllegalStateException(
                    "app.notification.email.enabled is true but app.notification.email.to (NOTIFY_EMAIL_TO) is empty");
        }
    }

    @Override
    public void send(BookingNotification n) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (from != null && !from.isBlank()) {
            message.setFrom(from);
        }
        message.setTo(to.split("\\s*,\\s*"));
        message.setSubject("New booking request #" + n.bookingId() + " - " + n.serviceName() + ", "
                + n.bookingDate().format(DATE) + " " + n.bookingTime().format(TIME));
        message.setText(body(n));
        mailSender.send(message);
    }

    private static String body(BookingNotification n) {
        StringBuilder text = new StringBuilder();
        text.append("A new booking request is waiting for approval.\n\n")
                .append("Customer: ").append(n.customerName()).append('\n')
                .append("Phone: ").append(displayPhone(n.customerPhone())).append('\n')
                .append("Service: ").append(n.serviceName()).append('\n')
                .append("Preferred time: ").append(n.bookingDate().format(DATE))
                .append(" at ").append(n.bookingTime().format(TIME)).append('\n');
        if (n.customerNote() != null && !n.customerNote().isBlank()) {
            text.append("Note: ").append(n.customerNote()).append('\n');
        }
        text.append("\nOpen the admin panel to approve or reject it, then call the customer to confirm.\n");
        return text.toString();
    }

    /** "919876543210" -> "+91 98765 43210". */
    private static String displayPhone(String phone) {
        if (phone != null && phone.length() == 12) {
            return "+" + phone.substring(0, 2) + " " + phone.substring(2, 7) + " " + phone.substring(7);
        }
        return phone;
    }
}
