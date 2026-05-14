package com.example.ecommerce.backend.order.service;

import com.example.ecommerce.backend.order.entity.Order;

/**
 * Service contract for order cancellation operations.
 *
 * @author Pial Kanti Samadder
 */
public interface OrderCancellationService {

    /**
     * Cancels a confirmed order and releases reserved inventory.
     *
     * @param order order to cancel
     * @param modifiedBy user performing cancellation
     */
    void cancelConfirmedOrder(Order order, Long modifiedBy);
}