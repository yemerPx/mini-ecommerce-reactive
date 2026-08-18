package com.ecommerce.order.messaging;

import java.util.List;

import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.jboss.logging.Logger;

import com.ecommerce.order.model.OutboxEvent;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.scheduler.Scheduled;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class OrderOutboxRelay {
    private static final Logger LOG = Logger.getLogger(OrderOutboxRelay.class);
    @Inject @Channel("order-events") Emitter<String> emitter;

    @Scheduled(every = "1s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void publishPending() {
        OutboxEvent.<OutboxEvent>list("published", false)
                .onItem().transformToMulti(Multi.createFrom()::iterable)
                .onItem().transformToUniAndConcatenate(event -> io.smallrye.mutiny.Uni.createFrom().completionStage(emitter.send(event.payload))
                        .chain(() -> Panache.withTransaction(() -> {
                            event.published = true;
                            return event.persist();
                        }))
                        .invoke(() -> LOG.infov("Published {0} for order {1}", event.eventType, event.aggregateId)))
                .collect().asList()
                .subscribe().with(ignored -> { }, failure -> LOG.error("Could not relay order outbox events", failure));
    }
}
