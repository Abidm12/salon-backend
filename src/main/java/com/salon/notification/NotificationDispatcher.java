package com.salon.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends notifications only after the booking change is committed, and never lets a
 * failed send undo or break the booking itself.
 */
@Component
class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final NotificationService notificationService;

    NotificationDispatcher(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onBookingNotification(BookingNotification notification) {
        try {
            notificationService.send(notification);
        } catch (RuntimeException e) {
            log.error("Failed to send {} notification for booking #{}", notification.type(), notification.bookingId(), e);
        }
    }
}
