package com.example.ecommerce.backend.payment.dto.response;

import com.example.ecommerce.backend.payment.enums.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Response payload describing a Stripe payment attempt.
 */
@Schema(description = "Stripe payment attempt details for a customer order.")
public record PaymentResponse(

        @Schema(description = "Payment history identifier.", example = "1")
        Long id,

        @Schema(description = "Associated order identifier.", example = "10")
        Long orderId,

        @Schema(description = "Stripe Checkout Session identifier.", example = "cs_test_a1b2c3")
        String sessionId,

        @Schema(description = "Stripe hosted checkout URL.")
        String paymentLink,

        @Schema(description = "Current payment status.", example = "INITIATED")
        PaymentStatus status,

        @Schema(description = "Payment expiration timestamp.")
        LocalDateTime expiresAt,

        @Schema(description = "Creation timestamp.")
        LocalDateTime createdAt,

        @Schema(description = "Last modification timestamp.")
        LocalDateTime modifiedAt
) {
}