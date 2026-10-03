package com.salon.product;

import com.salon.common.DuplicateResourceException;
import com.salon.common.InvalidOperationException;
import com.salon.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductCatalogService {

    private static final int DEFAULT_LOW_STOCK_THRESHOLD = 5;

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;

    public ProductCatalogService(ProductRepository productRepository,
                                 StockMovementRepository stockMovementRepository) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    // ---- public ----

    public List<PublicProductResponse> listPublic() {
        return productRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
                .map(PublicProductResponse::from)
                .toList();
    }

    // ---- admin: products ----

    public List<AdminProductResponse> listAdmin(boolean lowStockOnly) {
        return productRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .filter(p -> !lowStockOnly || p.isLowStock())
                .map(AdminProductResponse::from)
                .toList();
    }

    public AdminProductResponse getAdmin(Long id) {
        return AdminProductResponse.from(find(id));
    }

    @Transactional
    public AdminProductResponse create(ProductRequest request) {
        String name = request.name().trim();
        if (productRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A product named '" + name + "' already exists");
        }
        Product product = new Product();
        apply(product, request, name);
        return AdminProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public AdminProductResponse update(Long id, ProductRequest request) {
        Product product = find(id);
        String name = request.name().trim();
        if (productRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("A product named '" + name + "' already exists");
        }
        apply(product, request, name);
        return AdminProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public AdminProductResponse setActive(Long id, boolean active) {
        Product product = find(id);
        product.setActive(active);
        return AdminProductResponse.from(productRepository.save(product));
    }

    /** Hard delete: also removes the product's stock log. Prefer deactivating to keep history. */
    @Transactional
    public void delete(Long id) {
        Product product = find(id);
        stockMovementRepository.deleteByProductId(id);
        productRepository.delete(product);
    }

    // ---- admin: stock ----

    @Transactional
    public StockMovementResponse adjustStock(Long productId, StockAdjustmentRequest request, String adminEmail) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + productId + " not found"));

        int before = product.getStockQuantity();
        int quantity = request.quantity();

        int after = switch (request.type()) {
            case STOCK_IN -> {
                requirePositive(quantity);
                yield before + quantity;
            }
            case STOCK_OUT -> {
                requirePositive(quantity);
                if (quantity > before) {
                    throw new InvalidOperationException(
                            "Cannot remove " + quantity + " units; only " + before + " in stock");
                }
                yield before - quantity;
            }
            case ADJUSTMENT -> quantity;
        };

        product.setStockQuantity(after);
        productRepository.save(product);

        StockMovement movement = StockMovement.builder()
                .product(product)
                .type(request.type())
                .quantityChange(after - before)
                .quantityAfter(after)
                .note(request.note() == null || request.note().isBlank() ? null : request.note().trim())
                .createdBy(adminEmail)
                .build();
        return StockMovementResponse.from(stockMovementRepository.save(movement));
    }

    /** Latest 100 movements for a product, newest first. */
    public List<StockMovementResponse> stockLog(Long productId) {
        find(productId);
        return stockMovementRepository.findTop100ByProductIdOrderByCreatedAtDescIdDesc(productId).stream()
                .map(StockMovementResponse::from)
                .toList();
    }

    // ---- helpers ----

    private Product find(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " not found"));
    }

    private static void requirePositive(int quantity) {
        if (quantity < 1) {
            throw new InvalidOperationException("Quantity must be at least 1");
        }
    }

    private void apply(Product product, ProductRequest request, String trimmedName) {
        product.setName(trimmedName);
        product.setDescription(trimOrNull(request.description()));
        product.setCategory(trimOrNull(request.category()));
        product.setPrice(request.price());
        product.setImageUrl(trimOrNull(request.imageUrl()));
        product.setModelUrl(trimOrNull(request.modelUrl()));
        product.setLowStockThreshold(
                request.lowStockThreshold() == null ? DEFAULT_LOW_STOCK_THRESHOLD : request.lowStockThreshold());
        product.setActive(request.active() == null || request.active());
        product.setDisplayOrder(request.displayOrder() == null ? 0 : request.displayOrder());
    }

    private static String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
