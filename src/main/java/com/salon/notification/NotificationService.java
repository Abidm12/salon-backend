package com.salon.notification;

/** Notifies the salon team about a new booking request (email today; other channels can be added later). */
public interface NotificationService {

    void send(BookingNotification notification);
}
