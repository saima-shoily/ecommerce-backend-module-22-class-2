package com.example.ecommerce.backend.order.entity;

/**
 * Lifecycle state for customer orders.
 */
public enum OrderStatus {

    CREATED,
    CONFIRMED,
    PAID,
    CANCELLED
}