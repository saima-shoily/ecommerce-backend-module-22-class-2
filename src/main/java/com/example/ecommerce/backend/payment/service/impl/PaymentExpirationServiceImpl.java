package com.example.ecommerce.backend.payment.service.impl;

import com.example.ecommerce.backend.order.entity.Order;
import com.example.ecommerce.backend.order.entity.OrderStatus;
import com.example.ecommerce.backend.order.service.OrderCancellationService;
import com.example.ecommerce.backend.payment.entity.PaymentHistory;
import com.example.ecommerce.backend.payment.enums.PaymentStatus;
import com.example.ecommerce.backend.payment.repository.PaymentHistoryRepository;
import com.example.ecommerce.backend.payment.service.PaymentExpirationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentExpirationServiceImpl implements PaymentExpirationService {

    private final PaymentHistoryRepository paymentHistoryRepository;
    private final OrderCancellationService orderCancellationService;

    /**
     * Fetch all expired INITIATED payments where order is still CONFIRMED.
     */
    @Override
    public List<PaymentHistory> findExpiredPayments(LocalDateTime now) {
        return paymentHistoryRepository.findExpiredPayments(
                PaymentStatus.INITIATED,
                OrderStatus.CONFIRMED,
                now
        );
    }

    /**
     * Expire a single payment record safely.
     */
    @Override
    @Transactional
    public void expirePayment(Long paymentHistoryId) {

        PaymentHistory payment = paymentHistoryRepository.findById(paymentHistoryId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Payment not found: " + paymentHistoryId)
                );

        if (payment.getStatus() == PaymentStatus.SUCCESS ||
                payment.getStatus() == PaymentStatus.CANCELLED) {
            return;
        }

        Order order = payment.getOrder();
        if (OrderStatus.CONFIRMED.equals(order.getStatus())) {
            orderCancellationService.cancelConfirmedOrder(order, order.getUserId());
        }

        payment.setStatus(PaymentStatus.CANCELLED);

        paymentHistoryRepository.save(payment);
    }
}
