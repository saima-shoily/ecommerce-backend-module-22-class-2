package com.example.ecommerce.backend.payment.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Configuration
@ConfigurationProperties(prefix = "stripe")
@Getter
@Setter
@Validated
@Slf4j
public class StripeConfig {

    @NotBlank(message = "Stripe API key must not be empty")
    private String apiKey;

    @NotBlank(message = "Stripe success URL must not be empty")
    private String successUrl;

    @NotBlank(message = "Stripe cancel URL must not be empty")
    private String cancelUrl;

    @NotBlank(message = "Stripe currency must not be empty")
    private String currency;

    private boolean mockEnabled;

    @PostConstruct
    public void init() {
        if (apiKey == null) {
            throw new IllegalStateException("Stripe API key is missing");
        }
        Stripe.apiKey = apiKey;
    }
}
