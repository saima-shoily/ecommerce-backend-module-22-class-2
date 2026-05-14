package com.example.ecommerce.backend.cart.controller;

import com.example.ecommerce.backend.cart.dto.request.CartItemAddRequest;
import com.example.ecommerce.backend.cart.dto.response.CartResponse;
import com.example.ecommerce.backend.cart.service.CartService;
import com.example.ecommerce.backend.common.constants.ApiEndpoints;
import com.example.ecommerce.backend.common.dto.response.ApiResponse;
import com.example.ecommerce.backend.product.dto.response.ProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for shopping cart operations.
 */
@RestController
@RequestMapping(ApiEndpoints.Cart.BASE_CART)
@RequiredArgsConstructor
@Tag(
        name = "Cart",
        description = "Operations for managing the current user's shopping cart"
)
public class CartController {

    private static final Long CURRENT_USER_ID = 1L;

    private final CartService cartService;

    /**
     * Add product item to cart.
     */
    @Operation(
            summary = "Add item to cart",
            description = "Adds a product to the current user's shopping cart."
    )
    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            @Valid @RequestBody CartItemAddRequest request
    ) {

        CartResponse response =
                cartService.addItem(CURRENT_USER_ID, request);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    /**
     * Get current cart.
     */
    @Operation(
            summary = "Get current cart",
            description = "Returns current cart details including totals."
    )
    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart() {

        CartResponse response =
                cartService.getCart(CURRENT_USER_ID);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    /**
     * Get suggested products based on cart items.
     */
    @Operation(
            summary = "Get cart suggestions",
            description = "Returns up to 3 recommended products."
    )
    @GetMapping("/suggestions")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> suggestions() {

        List<ProductResponse> suggestions =
                cartService.getCartSuggestions(CURRENT_USER_ID);

        return ResponseEntity.ok(
                ApiResponse.success(suggestions)
        );
    }
}
