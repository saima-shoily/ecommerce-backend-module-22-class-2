package com.example.ecommerce.backend.payment.service.impl;

import com.example.ecommerce.backend.common.exception.ResourceConflictException;
import com.example.ecommerce.backend.inventory.entity.Inventory;
import com.example.ecommerce.backend.inventory.repository.InventoryRepository;
import com.example.ecommerce.backend.order.entity.Order;
import com.example.ecommerce.backend.order.entity.OrderItem;
import com.example.ecommerce.backend.order.entity.OrderStatus;
import com.example.ecommerce.backend.order.repository.OrderRepository;
import com.example.ecommerce.backend.order.service.OrderCancellationService;
import com.example.ecommerce.backend.payment.config.PaymentExpirationProperties;
import com.example.ecommerce.backend.payment.config.StripeConfig;
import com.example.ecommerce.backend.payment.dto.response.PaymentResponse;
import com.example.ecommerce.backend.payment.entity.PaymentHistory;
import com.example.ecommerce.backend.payment.enums.PaymentStatus;
import com.example.ecommerce.backend.payment.repository.PaymentHistoryRepository;
import com.example.ecommerce.backend.payment.service.PaymentService;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j

public class PaymentServiceImpl implements PaymentService {

    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final PaymentHistoryRepository paymentHistoryRepository;
    private final OrderCancellationService orderCancellationService;
    private final StripeConfig stripeConfig;
    private final PaymentExpirationProperties paymentExpirationProperties;

    // =========================================================
    // INITIATE PAYMENT
    // =========================================================
    @Override
    @Transactional
    public PaymentResponse initiatePayment(Long orderId) {

        log.info("Initiating Stripe payment for orderId={}", orderId);

        Order order = findOrder(orderId);

        validatePayableOrder(order);

        Optional<PaymentHistory> existing =
                paymentHistoryRepository.findTopByOrder_IdAndStatusOrderByCreatedAtDesc(
                        orderId,
                        PaymentStatus.INITIATED
                );

        if (existing.isPresent()) {

            PaymentHistory history = existing.get();

            if (history.getExpiresAt().isAfter(LocalDateTime.now())) {
                return toResponse(history);
            }

            expireStalePayment(history);
        }

        return createPayment(order);
    }

    // =========================================================
    // SUCCESS CALLBACK
    // =========================================================
    @Override
    @Transactional
    public void handleSuccessfulPayment(String sessionId) {

        PaymentHistory payment = findPaymentHistory(sessionId);

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return;
        }

        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            throw new ResourceConflictException(
                    "Cancelled payment cannot be marked successful."
            );
        }

        if (payment.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResourceConflictException(
                    "Expired payment cannot be marked successful."
            );
        }

        verifyStripePaymentSucceeded(sessionId);

        payment.setStatus(PaymentStatus.SUCCESS);

        Order order = payment.getOrder();

        order.getItems().forEach(this::consumeReservedInventory);

        order.setStatus(OrderStatus.PAID);

        orderRepository.save(order);

        paymentHistoryRepository.save(payment);
    }

    // =========================================================
    // FAILED CALLBACK
    // =========================================================
    @Override
    @Transactional
    public void handleFailedPayment(String sessionId) {

        PaymentHistory payment = findPaymentHistory(sessionId);

        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.FAILED
                || payment.getStatus() == PaymentStatus.CANCELLED) {

            return;
        }

        payment.setStatus(PaymentStatus.FAILED);

        Order order = payment.getOrder();
        if (OrderStatus.CONFIRMED.equals(order.getStatus())) {
            orderCancellationService.cancelConfirmedOrder(order, order.getUserId());
        }

        paymentHistoryRepository.save(payment);
    }

    // =========================================================
    // CREATE PAYMENT
    // =========================================================
    private PaymentResponse createPayment(Order order) {

        if (stripeConfig.isMockEnabled()) {
            return createMockPayment(order);
        }

        try {

            Session session = Session.create(buildSessionParams(order));

            PaymentHistory payment = PaymentHistory.builder()
                    .order(order)
                    .sessionId(session.getId())
                    .paymentLink(session.getUrl())
                    .status(PaymentStatus.INITIATED)
                    .expiresAt(
                            LocalDateTime.now()
                                    .plus(paymentExpirationProperties.getLifetime())
                    )
                    .build();

            PaymentHistory saved =
                    paymentHistoryRepository.saveAndFlush(payment);

            return toResponse(saved);

        } catch (StripeException ex) {

            log.error(
                    "Stripe payment creation failed for orderId={}",
                    order.getId(),
                    ex
            );

            throw new ResourceConflictException(
                    "Payment initiation failed. Try again."
            );
        }
    }

    // =========================================================
    // EXPIRE STALE PAYMENT
    // =========================================================
    private void expireStalePayment(PaymentHistory payment) {

        if (isMockSession(payment.getSessionId())) {
            payment.setStatus(PaymentStatus.CANCELLED);
            paymentHistoryRepository.save(payment);
            return;
        }

        try {

            Session.retrieve(payment.getSessionId()).expire();

        } catch (StripeException ex) {

            log.warn(
                    "Failed to expire Stripe session={}",
                    payment.getSessionId(),
                    ex
            );
        }

        payment.setStatus(PaymentStatus.CANCELLED);

        paymentHistoryRepository.save(payment);
    }

    // =========================================================
    // STRIPE SESSION PARAMS
    // =========================================================
    private SessionCreateParams buildSessionParams(Order order) {

        SessionCreateParams.Builder builder =
                SessionCreateParams.builder()
                        .setMode(SessionCreateParams.Mode.PAYMENT)
                        .setSuccessUrl(stripeConfig.getSuccessUrl())
                        .setCancelUrl(stripeConfig.getCancelUrl())
                        .setClientReferenceId(order.getId().toString());

        order.getItems().forEach(
                item -> builder.addLineItem(toStripeLineItem(item))
        );

        return builder.build();
    }

    private SessionCreateParams.LineItem toStripeLineItem(OrderItem item) {

        SessionCreateParams.LineItem.PriceData.ProductData product =
                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                        .setName(item.getProductName())
                        .build();

        SessionCreateParams.LineItem.PriceData price =
                SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency(stripeConfig.getCurrency())
                        .setUnitAmount(toMinor(item.getUnitPrice()))
                        .setProductData(product)
                        .build();

        return SessionCreateParams.LineItem.builder()
                .setQuantity(item.getQuantity().longValue())
                .setPriceData(price)
                .build();
    }

    private Long toMinor(Double amount) {

        return BigDecimal.valueOf(amount)
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
    }

    // =========================================================
    // INVENTORY
    // =========================================================
    private void consumeReservedInventory(OrderItem item) {

        Inventory inventory =
                inventoryRepository.findByProductId(item.getProductId())
                        .orElseThrow(
                                () -> new EntityNotFoundException(
                                        "Inventory not found"
                                )
                        );

        if (item.getQuantity() > inventory.getReservedQuantity()) {

            throw new ResourceConflictException(
                    "Invalid inventory state"
            );
        }

        inventory.setTotalQuantity(
                inventory.getTotalQuantity() - item.getQuantity()
        );

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - item.getQuantity()
        );

        inventoryRepository.save(inventory);
    }

    // =========================================================
    // VALIDATION
    // =========================================================
    private Order findOrder(Long id) {

        return orderRepository.findById(id)
                .orElseThrow(
                        () -> new EntityNotFoundException(
                                "Order not found"
                        )
                );
    }

    private PaymentHistory findPaymentHistory(String sessionId) {

        return paymentHistoryRepository.findBySessionId(sessionId)
                .orElseThrow(
                        () -> new EntityNotFoundException(
                                "Payment not found"
                        )
                );
    }

    private void validatePayableOrder(Order order) {

        if (order.getStatus() == OrderStatus.PAID) {

            throw new ResourceConflictException(
                    "Order already paid"
            );
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {

            throw new ResourceConflictException(
                    "Cancelled order"
            );
        }

        if (order.getStatus() != OrderStatus.CONFIRMED) {

            throw new ResourceConflictException(
                    "Only confirmed orders are payable"
            );
        }

        if (order.getItems() == null
                || order.getItems().isEmpty()) {

            throw new ResourceConflictException(
                    "Order has no items"
            );
        }
    }

    private void verifyStripePaymentSucceeded(String sessionId) {
        if (isMockSession(sessionId)) {
            return;
        }

        try {
            Session session = Session.retrieve(sessionId);
            if (!"paid".equals(session.getPaymentStatus())) {
                throw new ResourceConflictException(
                        "Stripe session is not paid."
                );
            }
        } catch (StripeException ex) {
            log.error("Stripe payment verification failed for sessionId={}", sessionId, ex);
            throw new ResourceConflictException(
                    "Payment verification failed. Try again."
            );
        }
    }

    private PaymentResponse createMockPayment(Order order) {
        String sessionId = "mock_" + UUID.randomUUID();
        String paymentLink = stripeConfig.getSuccessUrl()
                .replace("{CHECKOUT_SESSION_ID}", sessionId);

        PaymentHistory payment = PaymentHistory.builder()
                .order(order)
                .sessionId(sessionId)
                .paymentLink(paymentLink)
                .status(PaymentStatus.INITIATED)
                .expiresAt(
                        LocalDateTime.now()
                                .plus(paymentExpirationProperties.getLifetime())
                )
                .build();

        PaymentHistory saved =
                paymentHistoryRepository.saveAndFlush(payment);

        return toResponse(saved);
    }

    private boolean isMockSession(String sessionId) {
        return stripeConfig.isMockEnabled()
                && sessionId != null
                && sessionId.startsWith("mock_");
    }

    // =========================================================
    // RESPONSE MAPPER
    // =========================================================
    private PaymentResponse toResponse(PaymentHistory payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getSessionId(),
                payment.getPaymentLink(),
                payment.getStatus(),
                payment.getExpiresAt(),
                payment.getCreatedAt(),
                payment.getModifiedAt()
        );
    }
}
