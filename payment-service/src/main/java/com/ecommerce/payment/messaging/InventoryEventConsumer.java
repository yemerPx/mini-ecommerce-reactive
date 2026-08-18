package com.ecommerce.payment.messaging;

import java.time.Instant;
import java.util.UUID;

import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.model.OutboxEvent;
import com.ecommerce.payment.model.Payment;
import com.ecommerce.payment.model.PaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class InventoryEventConsumer {
    private static final Logger LOG = Logger.getLogger(InventoryEventConsumer.class);
    @Inject ObjectMapper mapper;
    @Inject PaymentGateway gateway;

    @Incoming("inventory-events")
    public Uni<Void> consume(String payload) throws Exception {
        JsonNode inventory = mapper.readTree(payload);
        String type = inventory.path("eventType").asText();
        if (!"StockReserved".equals(type) && !"StockRejected".equals(type)) {
            return Uni.createFrom().voidItem();
        }
        UUID orderId = UUID.fromString(inventory.path("aggregateId").asText());
        if ("StockRejected".equals(type)) {
            return saveResult(orderId, PaymentStatus.SKIPPED, "PaymentFailed");
        }
        return gateway.charge(orderId)
                .replaceWith(PaymentStatus.APPROVED)
                .onFailure().recoverWithItem(PaymentStatus.FAILED)
                .chain(status -> saveResult(orderId, status,
                        status == PaymentStatus.APPROVED ? "PaymentApproved" : "PaymentFailed"));
    }

    private Uni<Void> saveResult(UUID orderId, PaymentStatus status, String eventType) {
        return Panache.withTransaction(() -> Payment.<Payment>find("orderId", orderId).firstResult()
                .chain(existing -> {
                    if (existing != null) {
                        return Uni.createFrom().voidItem();
                    }
                    Payment payment = new Payment();
                    payment.orderId = orderId;
                    payment.status = status;
                    payment.createdAt = Instant.now();
                    return payment.persist()
                            .chain(() -> {
                                OutboxEvent event = new OutboxEvent();
                                event.aggregateId = orderId;
                                event.eventType = eventType;
                                event.payload = mapper.createObjectNode()
                                        .put("eventType", eventType)
                                        .put("aggregateId", orderId.toString())
                                        .toString();
                                event.published = false;
                                event.createdAt = Instant.now();
                                return event.persist();
                            }).replaceWithVoid();
                }))
                .invoke(() -> LOG.infov("Stored payment result {0} for order {1}", status, orderId));
    }
}
