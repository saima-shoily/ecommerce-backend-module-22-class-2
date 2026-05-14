package com.example.ecommerce.backend.payment.service;

import com.example.ecommerce.backend.payment.dto.response.PaymentResponse;



/**
 * Service contract for creating Stripe checkout sessions and handling payment lifecycle.
 *
 * <p>
 * Payment operations are tightly coupled with Order checkout but remain isolated
 * from order logic to keep payment integration replaceable (Stripe, PayPal, etc.).
 * </p>
 */
public interface PaymentService {

    /**
     * Creates a Stripe checkout session for an order that is already confirmed.
     *
     * <p>
     * Preconditions:
     * - Order must exist
     * - Order must be in CONFIRMED state
     * - Order must not already have a successful payment
     * </p>
     *
     * @param orderId order identifier
     * @return payment session details (Stripe checkout URL + sessionId)
     */
    PaymentResponse initiatePayment(Long orderId);

    /**
     * Marks payment as successful and finalizes the order.
     *
     * <p>
     * This method should be idempotent because Stripe webhooks may retry.
     * </p>
     *
     * @param sessionId Stripe checkout session id
     */
    void handleSuccessfulPayment(String sessionId);

    /**
     * Marks payment as failed without cancelling the order immediately.
     *
     * <p>
     * Order remains in CONFIRMED state and may be cancelled later by timeout job.
     * </p>
     *
     * @param sessionId Stripe checkout session id
     */
    void handleFailedPayment(String sessionId);
}