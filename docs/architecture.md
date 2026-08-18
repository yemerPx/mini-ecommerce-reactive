# Architecture

```text
POST /orders -> Order Service + Postgres outbox -> Kafka order-events
                                                    |
                                                    v
                                      Inventory Service + Redis Lua reservation
                                                    |
                                                    v
                                           Kafka inventory-events
                                                    |
                                                    v
                    Payment Service + Postgres outbox + Retry/Circuit Breaker
                                                    |
                                                    v
                                           Kafka payment-events -> Order status
```
