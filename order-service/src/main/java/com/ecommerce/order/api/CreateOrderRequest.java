package com.ecommerce.order.api;

public record CreateOrderRequest(String productId, int quantity, String customerId) {
}
