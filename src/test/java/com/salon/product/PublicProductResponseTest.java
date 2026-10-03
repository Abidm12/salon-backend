package com.salon.product;

import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The client requires that prices (and internal stock numbers) are never shown to public users.
 * This fails the build if someone adds such a field to the public DTO.
 */
class PublicProductResponseTest {

    @Test
    void publicResponseNeverExposesPriceOrStock() {
        boolean hasForbiddenField = Arrays.stream(PublicProductResponse.class.getRecordComponents())
                .map(RecordComponent::getName)
                .map(String::toLowerCase)
                .anyMatch(n -> n.contains("price") || n.contains("cost") || n.contains("amount")
                        || n.contains("rate") || n.contains("stock") || n.contains("quantity")
                        || n.contains("threshold"));

        assertFalse(hasForbiddenField, "PublicProductResponse must not contain price or stock information");
    }
}
