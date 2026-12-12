package com.salon.notification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmailNotificationServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Test
    void emailsEveryConfiguredRecipientWithTheBookingDetails() {
        EmailNotificationService email = new EmailNotificationService(
                mailSender, "sender@example.com", "owner@example.com, manager@example.com");

        email.send(notification("Please use organic colour"));

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        SimpleMailMessage message = sent.getValue();

        assertEquals("sender@example.com", message.getFrom());
        assertArrayEquals(new String[]{"owner@example.com", "manager@example.com"}, message.getTo());
        assertEquals("New booking request #7 - Haircut, Wed, 07 Oct 2026 5:00 PM", message.getSubject());
        assertTrue(message.getText().contains("Customer: Priya Sharma"));
        assertTrue(message.getText().contains("Phone: +91 98765 43210"));
        assertTrue(message.getText().contains("Service: Haircut"));
        assertTrue(message.getText().contains("Note: Please use organic colour"));
    }

    @Test
    void leavesOutTheNoteLineWhenThereIsNoNote() {
        EmailNotificationService email = new EmailNotificationService(mailSender, "", "owner@example.com");

        email.send(notification(null));

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        assertFalse(sent.getValue().getText().contains("Note:"));
    }

    @Test
    void refusesToStartWithoutARecipient() {
        EmailNotificationService email = new EmailNotificationService(mailSender, "sender@example.com", " ");

        assertThrows(IllegalStateException.class, email::requireRecipient);
    }

    private static BookingNotification notification(String note) {
        return new BookingNotification(7L, "Priya Sharma", "919876543210", "Haircut",
                LocalDate.of(2026, 10, 7), LocalTime.of(17, 0), note);
    }
}
