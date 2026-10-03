package com.salon.product;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/products")
public class PublicProductController {

    private final ProductCatalogService productService;

    public PublicProductController(ProductCatalogService productService) {
        this.productService = productService;
    }

    /** Active products only, no price and no stock. */
    @GetMapping
    public List<PublicProductResponse> list() {
        return productService.listPublic();
    }
}
