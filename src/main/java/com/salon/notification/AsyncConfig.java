package com.salon.notification;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Lets notifications run on a background thread (see NotificationDispatcher). */
@Configuration
@EnableAsync
class AsyncConfig {
}
