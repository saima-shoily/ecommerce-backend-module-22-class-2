package com.example.ecommerce.backend.cart.mapper;

import com.example.ecommerce.backend.cart.dto.response.CartItemResponse;
import com.example.ecommerce.backend.cart.dto.response.CartResponse;
import com.example.ecommerce.backend.cart.entity.Cart;
import com.example.ecommerce.backend.cart.entity.CartItem;
import com.example.ecommerce.backend.product.dto.response.ProductResponse;
import com.example.ecommerce.backend.product.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CartMapper {

    /**
     * Convert Cart → CartResponse
     */
    default CartResponse toResponse(Cart cart) {

        if (cart == null) {
            return null;
        }

        List<CartItem> items = cart.getItems() == null
                ? List.of()
                : cart.getItems();

        List<CartItemResponse> itemResponses = items.stream()
                .map(this::toItemResponse)
                .toList();

        return new CartResponse(
                cart.getId(),
                cart.getUserId(),
                itemResponses,
                calculateTotalQuantity(items),
                calculateSubtotal(items),
                cart.getCreatedAt(),
                cart.getModifiedAt(),
                cart.getCreatedBy(),
                cart.getModifiedBy()
        );
    }

    /**
     * Empty cart response
     */
    default CartResponse toEmptyResponse(Long userId) {
        return new CartResponse(
                null,
                userId,
                List.of(),
                0,
                0.0,
                null,
                null,
                null,
                null
        );
    }

    /**
     * CartItem → CartItemResponse
     */
    default CartItemResponse toItemResponse(CartItem item) {
        return new CartItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getQuantity() * item.getUnitPrice()
        );
    }

    /**
     * Product → ProductResponse (for suggestions)
     */
    default ProductResponse toProductResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getIsActive(),
                product.getCategory().getId(),
                product.getImageUrl(),
                product.getCreatedAt(),
                product.getModifiedAt(),
                product.getCreatedBy(),
                product.getModifiedBy()
        );
    }

    /**
     * Total quantity
     */
    default Integer calculateTotalQuantity(List<CartItem> items) {
        return items.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    /**
     * Subtotal
     */
    default Double calculateSubtotal(List<CartItem> items) {
        return items.stream()
                .mapToDouble(i -> i.getQuantity() * i.getUnitPrice())
                .sum();
    }
}
