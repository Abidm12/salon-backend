package com.salon.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findTop100ByProductIdOrderByCreatedAtDescIdDesc(Long productId);

    void deleteByProductId(Long productId);
}
