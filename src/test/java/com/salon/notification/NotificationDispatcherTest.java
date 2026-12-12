package com.salon.notification;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationDispatcherTest {

    @Mock
    private NotificationService notificationService;

    @Test
    void passesTheNotificationToTheService() {
        NotificationDispatcher dispatcher = new NotificationDispatcher(notificationService);
        BookingNotification notification = notification();

        dispatcher.onBookingNotification(notification);

        verify(notificationService).send(notification);
    }

    @Test
    void aFailedSendNeverReachesTheCaller() {
        NotificationDispatcher dispatcher = new NotificationDispatcher(notificationService);
        BookingNotification notification = notification();
        doThrow(new RuntimeException("SMTP down")).when(notificationService).send(notification);

        assertDoesNotThrow(() -> dispatcher.onBookingNotification(notification));
    }

    @Test
    void theLoggingFallbackMasksThePhoneNumber() {
        Logger logger = (Logger) LoggerFactory.getLogger(LoggingNotificationService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            new LoggingNotificationService().send(notification());

            String line = appender.list.get(0).getFormattedMessage();
            assertTrue(line.contains("********3210"));
            assertFalse(line.contains("919876543210"));
        } finally {
            logger.detachAppender(appender);
        }
    }

    private static BookingNotification notification() {
        return new BookingNotification(7L, "Priya Sharma", "919876543210", "Haircut",
                LocalDate.of(2026, 10, 7), LocalTime.of(17, 0), null);
    }
}
