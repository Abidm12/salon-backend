package com.salon.catalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/services")
public class PublicServiceController {

    private final ServiceCatalogService catalogService;

    public PublicServiceController(ServiceCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /** Active services only, no prices. */
    @GetMapping
    public List<PublicServiceResponse> list() {
        return catalogService.listPublic();
    }
}
