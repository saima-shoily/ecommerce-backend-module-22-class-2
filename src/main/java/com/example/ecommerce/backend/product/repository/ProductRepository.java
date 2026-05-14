package com.example.ecommerce.backend.product.repository;

import com.example.ecommerce.backend.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for product catalog persistence operations.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Checks whether a product already exists for the supplied SKU.
     */
    boolean existsBySku(String sku);

    /**
     * Finds candidate products for cart suggestions.
     *
     * Rules:
     * - Same category
     * - Within price range
     * - Only active products
     */
    @Query("""
        SELECT p FROM Product p
        WHERE p.category.id = :categoryId
          AND p.price BETWEEN :minPrice AND :maxPrice
          AND p.isActive = true
    """)
    List<Product> findByCategoryIdAndPriceBetween(
            @Param("categoryId") Long categoryId,
            @Param("minPrice") Double minPrice,
            @Param("maxPrice") Double maxPrice
    );
}