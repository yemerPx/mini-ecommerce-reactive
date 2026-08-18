package com.ecommerce.payment.model;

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
@Table(name = "payments")
public class Payment extends PanacheEntityBase {
    @Id @GeneratedValue
    public UUID id;
    public UUID orderId;
    @Enumerated(EnumType.STRING)
    public PaymentStatus status;
    public Instant createdAt;
}
