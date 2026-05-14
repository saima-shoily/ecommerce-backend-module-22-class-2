package com.example.ecommerce.backend.order.mapper;

import com.example.ecommerce.backend.order.dto.response.OrderItemResponse;
import com.example.ecommerce.backend.order.dto.response.OrderResponse;
import com.example.ecommerce.backend.order.entity.Order;
import com.example.ecommerce.backend.order.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrderMapper {

    default OrderResponse toResponse(Order order) {

        if (order == null) {
            return null;
        }

        List<OrderItemResponse> items = (order.getItems() == null)
                ? List.of()
                : order.getItems()
                .stream()
                .map(this::toItemResponse)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getUserId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCancelledAt(),
                items,
                order.getCreatedAt(),
                order.getModifiedAt(),
                order.getCreatedBy(),
                order.getModifiedBy()
        );
    }

    default OrderItemResponse toItemResponse(OrderItem item) {

        if (item == null) {
            return null;
        }

        return new OrderItemResponse(
                item.getId(),
                item.getProductId(),
                item.getProductName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getTotalPrice()
        );
    }
}