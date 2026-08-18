package com.ecommerce.payment.gateway;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.jboss.logging.Logger;

import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PaymentGateway {
    private static final Logger LOG = Logger.getLogger(PaymentGateway.class);
    private final AtomicBoolean forceFailure = new AtomicBoolean();

    @Retry(maxRetries = 2, delay = 100)
    @CircuitBreaker(requestVolumeThreshold = 10, failureRatio = 0.4, delay = 5000)
    public Uni<Void> charge(UUID orderId) {
        return Uni.createFrom().deferred(() -> {
            if (forceFailure.get() || ThreadLocalRandom.current().nextInt(10) < 3) {
                LOG.warnv("Payment gateway failed for order {0}", orderId);
                return Uni.createFrom().failure(new RuntimeException("Simulated payment gateway timeout"));
            }
            LOG.infov("Payment gateway approved order {0}", orderId);
            return Uni.createFrom().voidItem();
        });
    }

    public void forceFailure(boolean enabled) {
        forceFailure.set(enabled);
    }
}
