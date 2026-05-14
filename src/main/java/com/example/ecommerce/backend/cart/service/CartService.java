package com.example.ecommerce.backend.cart.service;

import com.example.ecommerce.backend.cart.dto.request.CartItemAddRequest;
import com.example.ecommerce.backend.cart.dto.response.CartResponse;
import com.example.ecommerce.backend.product.dto.response.ProductResponse;

import java.util.List;

/**
 * Service interface for shopping cart operations.
 */
public interface CartService {

    /**
     * Adds a product item to the user's cart.
     *
     * @param userId owner user identifier
     * @param request cart item request
     * @return updated cart response
     */
    CartResponse addItem(Long userId, CartItemAddRequest request);

    /**
     * Retrieves the user's current cart.
     *
     * @param userId owner user identifier
     * @return cart response
     */
    CartResponse getCart(Long userId);

    /**
     * Clears all items from a cart.
     *
     * @param userId owner user identifier
     * @param cartId cart identifier
     */
    void clearCart(Long userId, Long cartId);

    /**
     * Returns suggested products based on current cart items.
     *
     * @param userId owner user identifier
     * @return suggested product list
     */
    List<ProductResponse> getCartSuggestions(Long userId);
}