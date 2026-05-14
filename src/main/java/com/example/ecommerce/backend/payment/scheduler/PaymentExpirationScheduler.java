package com.example.ecommerce.backend.payment.scheduler;

import com.example.ecommerce.backend.payment.entity.PaymentHistory;
import com.example.ecommerce.backend.payment.enums.PaymentStatus;
import com.example.ecommerce.backend.order.entity.OrderStatus;
import com.example.ecommerce.backend.payment.repository.PaymentHistoryRepository;
import com.example.ecommerce.backend.payment.service.PaymentExpirationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentExpirationScheduler {

    private final PaymentHistoryRepository paymentHistoryRepository;
    private final PaymentExpirationService paymentExpirationService;

    @Scheduled(fixedDelayString = "${payment.expiration.check-delay}")
    public void expireOverduePayments() {

        List<PaymentHistory> expiredPayments =
                paymentHistoryRepository.findExpiredPayments(
                        PaymentStatus.INITIATED,
                        OrderStatus.CONFIRMED,
                        LocalDateTime.now()
                );

        if (expiredPayments.isEmpty()) {
            return;
        }

        log.info("Processing expired payments. count={}", expiredPayments.size());

        expiredPayments.forEach(payment -> {
            try {
                paymentExpirationService.expirePayment(payment.getId());
            } catch (RuntimeException exception) {
                log.error(
                        "Expired payment processing failed. paymentId={}",
                        payment.getId(),
                        exception
                );
            }
        });
    }
}
