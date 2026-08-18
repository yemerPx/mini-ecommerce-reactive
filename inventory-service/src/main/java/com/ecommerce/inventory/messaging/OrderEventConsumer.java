package com.ecommerce.inventory.messaging;

import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

import com.ecommerce.inventory.api.InventoryResource;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.redis.client.reactive.ReactiveRedisClient;
import io.quarkus.redis.datasource.ReactiveRedisDataSource;
import io.quarkus.redis.datasource.value.ReactiveValueCommands;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class OrderEventConsumer {
    private static final Logger LOG = Logger.getLogger(OrderEventConsumer.class);
    private static final String RESERVE_STOCK = """
            if redis.call('EXISTS', KEYS[2]) == 1 then return 2 end
            local stock = tonumber(redis.call('GET', KEYS[1]) or '0')
            local requested = tonumber(ARGV[1])
            if stock < requested then
              redis.call('SET', KEYS[2], 'rejected')
              return 0
            end
            redis.call('DECRBY', KEYS[1], requested)
            redis.call('SET', KEYS[2], 'reserved')
            return 1
            """;

    @Inject ObjectMapper mapper;
    @Inject ReactiveRedisClient redis;
    @Inject @Channel("inventory-events") Emitter<String> emitter;

    @Incoming("order-events")
    public Uni<Void> consume(String payload) throws Exception {
        JsonNode order = mapper.readTree(payload);
        if (!"OrderCreated".equals(order.path("eventType").asText())) {
            return Uni.createFrom().voidItem();
        }
        String orderId = order.path("aggregateId").asText();
        String productId = order.path("productId").asText();
        int quantity = order.path("quantity").asInt();
        if (orderId.isBlank() || productId.isBlank() || quantity <= 0) {
            return Uni.createFrom().failure(new IllegalArgumentException("Invalid OrderCreated event"));
        }
        return redis.eval(java.util.List.of(RESERVE_STOCK, "2", InventoryResource.stockKey(productId),
                        "reservation:" + orderId, Integer.toString(quantity)))
                .onItem().transform(response -> response.toInteger())
                .chain(result -> {
                    String eventType = result == 1 || result == 2 ? "StockReserved" : "StockRejected";
                    String event = mapper.createObjectNode()
                            .put("eventType", eventType)
                            .put("aggregateId", orderId)
                            .put("productId", productId)
                            .put("quantity", quantity)
                            .toString();
                    return Uni.createFrom().completionStage(emitter.send(event))
                            .invoke(() -> LOG.infov("Published {0} for order {1}", eventType, orderId));
                });
    }
}
