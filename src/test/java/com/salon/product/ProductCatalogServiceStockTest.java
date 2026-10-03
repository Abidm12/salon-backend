package com.salon.product;

import com.salon.common.InvalidOperationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductCatalogServiceStockTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private StockMovementRepository stockMovementRepository;

    private ProductCatalogService service;
    private Product product;

    @BeforeEach
    void setUp() {
        service = new ProductCatalogService(productRepository, stockMovementRepository);
        product = Product.builder()
                .id(1L).name("Argan Oil").price(new BigDecimal("499.00"))
                .stockQuantity(10).lowStockThreshold(3).active(true).build();
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));
        lenient().when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void stockInAddsQuantityAndLogsMovement() {
        StockMovementResponse result = service.adjustStock(
                1L, new StockAdjustmentRequest(StockMovementType.STOCK_IN, 5, "Delivery"), "admin@salon.com");

        assertEquals(15, product.getStockQuantity());
        assertEquals(5, result.quantityChange());
        assertEquals(15, result.quantityAfter());

        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(captor.capture());
        assertEquals("admin@salon.com", captor.getValue().getCreatedBy());
    }

    @Test
    void stockOutBeyondAvailableIsRejectedAndNothingIsLogged() {
        assertThrows(InvalidOperationException.class, () -> service.adjustStock(
                1L, new StockAdjustmentRequest(StockMovementType.STOCK_OUT, 11, null), "admin@salon.com"));

        assertEquals(10, product.getStockQuantity());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void adjustmentSetsNewTotalAndLogsSignedDifference() {
        StockMovementResponse result = service.adjustStock(
                1L, new StockAdjustmentRequest(StockMovementType.ADJUSTMENT, 4, "Recount"), "admin@salon.com");

        assertEquals(4, product.getStockQuantity());
        assertEquals(-6, result.quantityChange());
        assertEquals(4, result.quantityAfter());
    }
}
