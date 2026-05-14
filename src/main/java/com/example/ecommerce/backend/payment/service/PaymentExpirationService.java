package com.example.ecommerce.backend.payment.service;

import com.example.ecommerce.backend.payment.entity.PaymentHistory;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for handling expired payment cleanup logic.
 */
public interface PaymentExpirationService {

    /**
     * Finds all expired payment attempts that should be cancelled.
     */
    List<PaymentHistory> findExpiredPayments(LocalDateTime now);

    /**
     * Expires a single payment by ID.
     */
    void expirePayment(Long paymentHistoryId);
}