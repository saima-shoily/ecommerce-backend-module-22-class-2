package com.example.ecommerce.backend.cart.service.impl;

import com.example.ecommerce.backend.cart.dto.request.CartItemAddRequest;
import com.example.ecommerce.backend.cart.dto.response.CartResponse;
import com.example.ecommerce.backend.product.dto.response.ProductResponse;
import com.example.ecommerce.backend.cart.entity.Cart;
import com.example.ecommerce.backend.cart.entity.CartItem;
import com.example.ecommerce.backend.cart.mapper.CartMapper;
import com.example.ecommerce.backend.cart.repository.CartRepository;
import com.example.ecommerce.backend.cart.service.CartService;
import com.example.ecommerce.backend.common.exception.ResourceConflictException;
import com.example.ecommerce.backend.inventory.entity.Inventory;
import com.example.ecommerce.backend.inventory.repository.InventoryRepository;
import com.example.ecommerce.backend.product.entity.Product;
import com.example.ecommerce.backend.product.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final CartMapper cartMapper;

    // =========================================================
    // ADD ITEM
    // =========================================================
    @Override
    @Transactional
    public CartResponse addItem(Long userId, CartItemAddRequest request) {

        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new EntityNotFoundException("Product not found"));

        if (Boolean.FALSE.equals(product.getIsActive())) {
            throw new ResourceConflictException("Inactive product cannot be added");
        }

        Inventory inventory = inventoryRepository.findByProductId(request.productId())
                .orElseThrow(() -> new EntityNotFoundException("Inventory not found"));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createCart(userId));

        CartItem item = findItemByProductId(cart, request.productId()).orElse(null);

        int newQty = request.quantity() + (item != null ? item.getQuantity() : 0);

        validateStock(inventory, newQty);

        if (item != null) {
            item.setQuantity(newQty);
        } else {
            cart.getItems().add(
                    CartItem.builder()
                            .cart(cart)
                            .product(product)
                            .quantity(request.quantity())
                            .unitPrice(product.getPrice())
                            .build()
            );
        }

        return cartMapper.toResponse(cartRepository.save(cart));
    }

    // =========================================================
    // GET CART
    // =========================================================
    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        return cartRepository.findByUserId(userId)
                .map(cartMapper::toResponse)
                .orElseGet(() -> cartMapper.toEmptyResponse(userId));
    }

    // =========================================================
    // CLEAR CART
    // =========================================================
    @Override
    @Transactional
    public void clearCart(Long userId, Long cartId) {

        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new EntityNotFoundException("Cart not found"));

        if (!cart.getUserId().equals(userId)) {
            throw new ResourceConflictException("Unauthorized cart access");
        }

        cart.getItems().clear();
        cartRepository.save(cart);
    }

    // =========================================================
    // SUGGESTIONS
    // =========================================================
    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getCartSuggestions(Long userId) {

        Cart cart = cartRepository.findByUserId(userId).orElse(null);

        if (cart == null || cart.getItems().isEmpty()) {
            return List.of();
        }

        Set<Long> excluded = cart.getItems().stream()
                .map(i -> i.getProduct().getId())
                .collect(Collectors.toSet());

        List<ProductResponse> result = new ArrayList<>();

        List<CartItem> sortedItems = cart.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getPrice()))
                .toList();

        for (CartItem item : sortedItems) {
            if (result.size() == 3) {
                break;
            }

            Product base = item.getProduct();
            Long categoryId = base.getCategory().getId();
            Double minPrice = base.getPrice() - 100;
            Double maxPrice = base.getPrice() + 100;

            Product best = productRepository.findByCategoryIdAndPriceBetween(
                            categoryId,
                            minPrice,
                            maxPrice
                    )
                    .stream()
                    .filter(p -> !excluded.contains(p.getId()))
                    .min(Comparator.comparing(p ->
                            levenshtein(base.getName(), p.getName())
                    ))
                    .orElse(null);

            if (best != null) {
                result.add(mapToResponse(best));
                excluded.add(best.getId());
            }
        }

        return result;
    }

    // =========================================================
    // HELPERS
    // =========================================================
    private Cart createCart(Long userId) {
        Cart cart = new Cart();
        cart.setUserId(userId);
        return cartRepository.save(cart);
    }

    private Optional<CartItem> findItemByProductId(Cart cart, Long productId) {
        return cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(productId))
                .findFirst();
    }

    private void validateStock(Inventory inventory, int qty) {
        int available = inventory.getTotalQuantity() - inventory.getReservedQuantity();

        if (qty > available) {
            throw new ResourceConflictException("Insufficient stock");
        }
    }

    private int levenshtein(String a, String b) {

        if (a == null) return Integer.MAX_VALUE;
        if (b == null) return Integer.MAX_VALUE;

        a = a.toLowerCase(Locale.ROOT);
        b = b.toLowerCase(Locale.ROOT);

        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            for (int j = 0; j <= b.length(); j++) {

                if (i == 0) dp[i][j] = j;
                else if (j == 0) dp[i][j] = i;
                else if (a.charAt(i - 1) == b.charAt(j - 1))
                    dp[i][j] = dp[i - 1][j - 1];
                else
                    dp[i][j] = 1 + Math.min(
                            dp[i - 1][j],
                            Math.min(dp[i][j - 1], dp[i - 1][j - 1])
                    );
            }
        }

        return dp[a.length()][b.length()];
    }

    private ProductResponse mapToResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getIsActive(),
                product.getCategory() != null ? product.getCategory().getId() : null,
                product.getImageUrl(),
                product.getCreatedAt(),
                product.getModifiedAt(),
                product.getCreatedBy(),
                product.getModifiedBy()
        );
    }
}
