package com.example.ecommerce.backend.order.repository;

import com.example.ecommerce.backend.order.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for order persistence operations.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @Override
    @EntityGraph(value = "Order.withItems")
    Optional<Order> findById(Long id);

    /**
     * Secure lookup: ensures order belongs to user.
     */
    @EntityGraph(value = "Order.withItems")
    Optional<Order> findByIdAndUserId(Long id, Long userId);
}