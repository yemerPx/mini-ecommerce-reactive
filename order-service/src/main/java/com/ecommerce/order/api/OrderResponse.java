package com.ecommerce.order.api;

import java.time.Instant;
import java.util.UUID;

import com.ecommerce.order.model.Order;

public record OrderResponse(UUID id, String productId, int quantity, String customerId, String status, Instant createdAt) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(order.id, order.productId, order.quantity, order.customerId,
                order.status.name(), order.createdAt);
    }
}
