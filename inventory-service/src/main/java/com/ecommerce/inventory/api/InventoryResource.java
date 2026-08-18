package com.ecommerce.inventory.api;

import io.quarkus.redis.datasource.ReactiveRedisDataSource;
import io.quarkus.redis.datasource.value.ReactiveValueCommands;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/inventory")
@Produces(MediaType.APPLICATION_JSON)
public class InventoryResource {
    private final ReactiveValueCommands<String, String> values;

    @Inject
    public InventoryResource(ReactiveRedisDataSource redis) {
        values = redis.value(String.class);
    }

    @POST
    @Path("/{productId}/seed")
    public Uni<Response> seed(@PathParam("productId") String productId, @QueryParam("qty") Integer quantity) {
        if (quantity == null || quantity < 0) {
            return Uni.createFrom().item(Response.status(Response.Status.BAD_REQUEST)
                    .entity("qty must be zero or greater").build());
        }
        return values.set(stockKey(productId), quantity.toString())
                .replaceWith(Response.ok(new StockResponse(productId, quantity)).build());
    }

    @GET
    @Path("/{productId}")
    public Uni<Response> get(@PathParam("productId") String productId) {
        return values.get(stockKey(productId))
                .onItem().transform(stock -> Response.ok(new StockResponse(productId, stock == null ? 0 : Integer.parseInt(stock))).build());
    }

    public static String stockKey(String productId) {
        return "stock:" + productId;
    }

    public record StockResponse(String productId, int quantity) { }
}
