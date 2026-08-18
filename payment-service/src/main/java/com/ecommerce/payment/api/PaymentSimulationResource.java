package com.ecommerce.payment.api;

import java.util.Map;

import com.ecommerce.payment.gateway.PaymentGateway;

import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/payment")
@Produces(MediaType.APPLICATION_JSON)
public class PaymentSimulationResource {
    @Inject PaymentGateway gateway;

    @POST
    @Path("/simulate-failure")
    public Map<String, Boolean> simulateFailure(@QueryParam("enabled") boolean enabled) {
        gateway.forceFailure(enabled);
        return Map.of("enabled", enabled);
    }
}
