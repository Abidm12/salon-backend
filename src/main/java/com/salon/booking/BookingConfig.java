package com.salon.booking;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class BookingConfig {

    /** Salon-local clock, so "today" and "now" follow Indian time regardless of the server's timezone. */
    @Bean
    Clock clock(BookingProperties properties) {
        return Clock.system(properties.zone());
    }
}
