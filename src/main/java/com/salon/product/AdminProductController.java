package com.salon.product;

import com.salon.catalog.ActiveRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductCatalogService productService;

    public AdminProductController(ProductCatalogService productService) {
        this.productService = productService;
    }

    /** All products. Add ?lowStock=true to see only products at or below their low-stock threshold. */
    @GetMapping
    public List<AdminProductResponse> list(@RequestParam(defaultValue = "false") boolean lowStock) {
        return productService.listAdmin(lowStock);
    }

    @GetMapping("/{id}")
    public AdminProductResponse get(@PathVariable Long id) {
        return productService.getAdmin(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminProductResponse create(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    public AdminProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @PatchMapping("/{id}/active")
    public AdminProductResponse setActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest request) {
        return productService.setActive(id, request.active());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.delete(id);
    }

    // ---- stock ----

    @PostMapping("/{id}/stock")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse adjustStock(@PathVariable Long id,
                                             @Valid @RequestBody StockAdjustmentRequest request,
                                             Authentication authentication) {
        return productService.adjustStock(id, request, authentication.getName());
    }

    @GetMapping("/{id}/stock-log")
    public List<StockMovementResponse> stockLog(@PathVariable Long id) {
        return productService.stockLog(id);
    }
}
