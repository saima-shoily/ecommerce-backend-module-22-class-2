package com.example.ecommerce.backend.payment.repository;

import com.example.ecommerce.backend.order.entity.OrderStatus;
import com.example.ecommerce.backend.payment.entity.PaymentHistory;
import com.example.ecommerce.backend.payment.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentHistoryRepository
        extends JpaRepository<PaymentHistory, Long> {

    /**
     * Find payment by Stripe session id.
     */
    Optional<PaymentHistory> findBySessionId(String sessionId);

    /**
     * Find latest payment attempt for an order.
     */
    Optional<PaymentHistory> findTopByOrder_IdAndStatusOrderByCreatedAtDesc(
            Long orderId,
            PaymentStatus status
    );

    /**
     * Find expired initiated payments.
     */
    @Query("""
            select distinct p
            from PaymentHistory p
            join fetch p.order o
            left join fetch o.items
            where p.status = :paymentStatus
              and o.status = :orderStatus
              and p.expiresAt <= :now
            """)
    List<PaymentHistory> findExpiredPayments(
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("orderStatus") OrderStatus orderStatus,
            @Param("now") LocalDateTime now
    );
}