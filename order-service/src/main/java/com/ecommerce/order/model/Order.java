package com.ecommerce.order.model;

import java.time.Instant;
import java.util.UUID;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
public class Order extends PanacheEntityBase {
    @Id @GeneratedValue
    public UUID id;
    public String productId;
    public int quantity;
    public String customerId;
    @Enumerated(EnumType.STRING)
    public OrderStatus status;
    public Instant createdAt;
}
