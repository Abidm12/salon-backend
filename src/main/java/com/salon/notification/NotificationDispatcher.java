package com.salon.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends notifications only after the booking is committed, on a background thread, and never
 * lets a slow or failed send affect the customer's request or undo the booking.
 */
@Component
public class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final NotificationService notificationService;

    NotificationDispatcher(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingNotification(BookingNotification notification) {
        try {
            notificationService.send(notification);
        } catch (RuntimeException e) {
            log.error("Failed to send notification for booking #{}", notification.bookingId(), e);
        }
    }
}
