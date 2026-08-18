package com.ecommerce.order.messaging;

import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class PaymentEventConsumer {
    private static final Logger LOG = Logger.getLogger(PaymentEventConsumer.class);
    @Inject ObjectMapper mapper;

    @Incoming("payment-events")
    public Uni<Void> consume(String payload) throws Exception {
        JsonNode event = mapper.readTree(payload);
        String type = event.path("eventType").asText();
        if (!"PaymentApproved".equals(type) && !"PaymentFailed".equals(type)) {
            return Uni.createFrom().voidItem();
        }
        java.util.UUID orderId = java.util.UUID.fromString(event.path("aggregateId").asText());
        return Panache.withTransaction(() -> Order.<Order>findById(orderId)
                .onItem().ifNotNull().invoke(order -> order.status = "PaymentApproved".equals(type)
                        ? OrderStatus.CONFIRMED : OrderStatus.CANCELLED)
                .replaceWithVoid())
                .invoke(() -> LOG.infov("Applied {0} to order {1}", type, orderId));
    }
}
