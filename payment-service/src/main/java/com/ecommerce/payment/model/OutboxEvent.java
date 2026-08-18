package com.ecommerce.payment.model;

import java.time.Instant;
import java.util.UUID;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent extends PanacheEntityBase {
    @Id @GeneratedValue
    public UUID id;
    public UUID aggregateId;
    public String eventType;
    @Lob
    public String payload;
    public boolean published;
    public Instant createdAt;
}
