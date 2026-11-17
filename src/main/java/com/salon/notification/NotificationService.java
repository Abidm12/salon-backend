package com.salon.notification;

/** Sends a booking message to the customer. Phase 6 replaces the logging stub with the WhatsApp implementation. */
public interface NotificationService {

    void send(BookingNotification notification);
}
