package com.salon.catalog;

import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The client requires that prices are never shown to public users.
 * This fails the build if someone adds a price-like field to the public DTO.
 */
class PublicServiceResponseTest {

    @Test
    void publicResponseNeverExposesPrice() {
        boolean hasPriceLikeField = Arrays.stream(PublicServiceResponse.class.getRecordComponents())
                .map(RecordComponent::getName)
                .map(String::toLowerCase)
                .anyMatch(n -> n.contains("price") || n.contains("cost") || n.contains("amount") || n.contains("rate"));

        assertFalse(hasPriceLikeField, "PublicServiceResponse must not contain price information");
    }
}
