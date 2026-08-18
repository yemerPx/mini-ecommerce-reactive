package com.ecommerce.order.api;

import java.time.Instant;

import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.model.OutboxEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OrderResource {
    @Inject ObjectMapper mapper;

    @POST
    @WithTransaction
    public Uni<Response> create(CreateOrderRequest request) {
        if (request == null || request.productId() == null || request.productId().isBlank()
                || request.customerId() == null || request.customerId().isBlank() || request.quantity() <= 0) {
            return Uni.createFrom().item(Response.status(Response.Status.BAD_REQUEST)
                    .entity("productId, customerId and a positive quantity are required").build());
        }

        Order order = new Order();
        order.productId = request.productId();
        order.quantity = request.quantity();
        order.customerId = request.customerId();
        order.status = OrderStatus.PENDING;
        order.createdAt = Instant.now();

        return order.persistAndFlush()
                .chain(() -> {
                    OutboxEvent event = new OutboxEvent();
                    event.aggregateId = order.id;
                    event.eventType = "OrderCreated";
                    event.payload = mapper.createObjectNode()
                            .put("eventType", event.eventType)
                            .put("aggregateId", order.id.toString())
                            .put("productId", order.productId)
                            .put("quantity", order.quantity)
                            .put("customerId", order.customerId)
                            .toString();
                    event.published = false;
                    event.createdAt = Instant.now();
                    return event.persist();
                })
                .replaceWith(Response.status(Response.Status.CREATED).entity(OrderResponse.from(order)).build());
    }

    @GET
    @Path("/{id}")
    public Uni<Response> get(@PathParam("id") java.util.UUID id) {
        return Order.<Order>findById(id)
                .onItem().transform(order -> order == null ? Response.status(Response.Status.NOT_FOUND).build()
                        : Response.ok(OrderResponse.from(order)).build());
    }
}
