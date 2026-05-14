package com.example.ecommerce.backend.inventory.service;

import com.example.ecommerce.backend.inventory.dto.request.InventoryCreateRequest;
import com.example.ecommerce.backend.inventory.dto.request.InventoryQuantityRequest;
import com.example.ecommerce.backend.inventory.dto.response.InventoryResponse;

/**
 * Service interface for product inventory management.
 */
public interface InventoryService {

    InventoryResponse create(InventoryCreateRequest request);

    InventoryResponse getByProductId(Long productId);

    InventoryResponse increase(Long productId, InventoryQuantityRequest request);

    InventoryResponse decrease(Long productId, InventoryQuantityRequest request);

    InventoryResponse reserve(Long productId, InventoryQuantityRequest request);

    InventoryResponse release(Long productId, InventoryQuantityRequest request);

    /**
     * Utility contract for availability check (used by Cart/Order services).
     */
    int getAvailableQuantity(Long productId);
}