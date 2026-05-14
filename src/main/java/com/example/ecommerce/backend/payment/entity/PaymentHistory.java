package com.example.ecommerce.backend.payment.entity;

import com.example.ecommerce.backend.common.entity.BaseEntity;
import com.example.ecommerce.backend.order.entity.Order;
import com.example.ecommerce.backend.payment.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Persistent record of a Stripe checkout payment attempt.
 */
@Entity
@Table(name = "payment_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentHistory extends BaseEntity {

    /**
     * Order associated with this payment attempt.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /**
     * Stripe Checkout Session identifier.
     */
    @Column(name = "session_id", nullable = false, unique = true, length = 255)
    private String sessionId;

    /**
     * Stripe hosted Checkout URL.
     */
    @Column(name = "payment_link", nullable = false, length = 2048)
    private String paymentLink;

    /**
     * Payment status.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    /**
     * Expiration timestamp.
     */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}