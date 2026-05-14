package com.example.ecommerce.backend.order.service.impl;

import com.example.ecommerce.backend.cart.entity.Cart;
import com.example.ecommerce.backend.cart.entity.CartItem;
import com.example.ecommerce.backend.cart.repository.CartRepository;
import com.example.ecommerce.backend.cart.service.CartService;
import com.example.ecommerce.backend.common.exception.ResourceConflictException;
import com.example.ecommerce.backend.inventory.entity.Inventory;
import com.example.ecommerce.backend.inventory.repository.InventoryRepository;
import com.example.ecommerce.backend.order.dto.request.CreateOrderRequest;
import com.example.ecommerce.backend.order.dto.response.OrderCheckoutResponse;
import com.example.ecommerce.backend.order.dto.response.OrderResponse;
import com.example.ecommerce.backend.order.entity.Order;
import com.example.ecommerce.backend.order.entity.OrderItem;
import com.example.ecommerce.backend.order.entity.OrderStatus;
import com.example.ecommerce.backend.order.mapper.OrderMapper;
import com.example.ecommerce.backend.order.repository.OrderRepository;
import com.example.ecommerce.backend.order.service.OrderCancellationService;
import com.example.ecommerce.backend.order.service.OrderService;
import com.example.ecommerce.backend.payment.dto.response.PaymentResponse;
import com.example.ecommerce.backend.payment.service.PaymentService;
import com.example.ecommerce.backend.product.entity.Product;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final InventoryRepository inventoryRepository;
    private final CartService cartService;
    private final OrderMapper orderMapper;
    private final PaymentService paymentService;
    private final OrderCancellationService orderCancellationService;

    @Override
    @Transactional
    public OrderCheckoutResponse placeOrder(Long userId, CreateOrderRequest request) {

        log.info("Starting checkout for userId={}, cartId={}", userId, request.cartId());

        Cart cart = cartRepository.findById(request.cartId())
                .orElseThrow(() ->
                        new EntityNotFoundException("Cart not found: " + request.cartId())
                );

        validateCartOwnership(cart, userId);
        validateCartHasItems(cart);

        Order order = new Order();
        order.setOrderNumber(UUID.randomUUID());
        order.setUserId(userId);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setTotalAmount(0.0);
        order.setItems(new ArrayList<>());

        cart.getItems().forEach(cartItem -> {

            Product product = cartItem.getProduct();

            validateActiveProduct(product);
            reserveInventory(product.getId(), cartItem.getQuantity());

            order.getItems().add(toOrderItem(order, cartItem));
        });

        double totalAmount = calculateTotalAmount(order);
        totalAmount = applyCouponDiscount(totalAmount, request.couponCode());

        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.saveAndFlush(order);

        cartService.clearCart(userId, cart.getId());

        PaymentResponse paymentResponse =
                paymentService.initiatePayment(savedOrder.getId());

        log.info("Checkout completed for userId={}, cartId={}, orderId={}",
                userId, cart.getId(), savedOrder.getId());

        return new OrderCheckoutResponse(
                orderMapper.toResponse(savedOrder),
                paymentResponse
        );
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long userId, Long orderId) {

        Order order = findOrderWithItems(orderId);

        validateOrderOwnership(order, userId);

        orderCancellationService.cancelConfirmedOrder(order, userId);

        Order savedOrder = orderRepository.saveAndFlush(order);

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long userId, Long orderId) {

        Order order = findOrderWithItems(orderId);
        validateOrderOwnership(order, userId);

        return orderMapper.toResponse(order);
    }

    // ================= HELPERS =================

    private Order findOrderWithItems(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Order not found: " + orderId)
                );
    }

    private void validateCartOwnership(Cart cart, Long userId) {
        if (!cart.getUserId().equals(userId)) {
            throw new ResourceConflictException("Cart does not belong to user");
        }
    }

    private void validateOrderOwnership(Order order, Long userId) {
        if (!order.getUserId().equals(userId)) {
            throw new ResourceConflictException("Order does not belong to user");
        }
    }

    private void validateCartHasItems(Cart cart) {
        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new ResourceConflictException("Cannot checkout empty cart");
        }
    }

    private void validateActiveProduct(Product product) {
        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new ResourceConflictException("Inactive product: " + product.getId());
        }
    }

    private void reserveInventory(Long productId, Integer quantity) {

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Inventory not found for product: " + productId)
                );

        int available = inventory.getTotalQuantity() - inventory.getReservedQuantity();

        if (quantity > available) {
            throw new ResourceConflictException("Insufficient inventory");
        }

        inventory.setReservedQuantity(inventory.getReservedQuantity() + quantity);
        inventoryRepository.save(inventory);
    }

    private OrderItem toOrderItem(Order order, CartItem cartItem) {

        Product product = cartItem.getProduct();

        double totalPrice = cartItem.getUnitPrice() * cartItem.getQuantity();

        return OrderItem.builder()
                .order(order)
                .productId(product.getId())
                .productName(product.getName())
                .unitPrice(cartItem.getUnitPrice())
                .quantity(cartItem.getQuantity())
                .totalPrice(totalPrice)
                .build();
    }

    private Double calculateTotalAmount(Order order) {
        return order.getItems()
                .stream()
                .mapToDouble(OrderItem::getTotalPrice)
                .sum();
    }

    private double applyCouponDiscount(double totalAmount, String coupon) {

        if (coupon == null || coupon.isBlank()) {
            return totalAmount;
        }

        double discountRate;
        double cap;

        switch (coupon.toUpperCase(Locale.ROOT)) {

            case "DESH10" -> {
                discountRate = 0.10;
                cap = 100;
            }

            case "NINE11" -> {
                discountRate = 0.11;
                cap = 200;
            }

            case "MIND20" -> {
                discountRate = 0.20;
                cap = 1000;
            }

            default -> throw new ResourceConflictException("Invalid coupon code: " + coupon);
        }

        double discount = totalAmount * discountRate;

        if (discount > cap) {
            discount = cap;
        }

        return totalAmount - discount;
    }
}
