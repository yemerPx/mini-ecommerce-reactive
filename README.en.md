# Reactive mini e-commerce

This system prevents concurrent orders from selling the same stock unit. An order is confirmed only after stock reservation and payment approval; payment failures consistently cancel it.

See the [architecture diagram](docs/architecture.md). Stack: Java 21, Quarkus, Mutiny, Kafka, Redis, and Postgres.

## Run locally

```bash
cd mini-ecommerce-reactive
docker compose up --build
```

Endpoints: Order `http://localhost:8081`, Inventory `http://localhost:8082`, Payment `http://localhost:8083`, Kafka UI `http://localhost:8080`. Dockerfiles build Mandrel native executables, so the final images contain no JVM. The first build takes longer than JVM mode because it compiles native code.

## Demo

```bash
curl -X POST "http://localhost:8082/inventory/keyboard/seed?qty=2"
curl -X POST http://localhost:8081/orders -H "Content-Type: application/json" -d '{"productId":"keyboard","quantity":1,"customerId":"ana"}'
curl http://localhost:8081/orders/ORDER_ID
```

Request quantity `3` to demonstrate no stock. Force a gateway failure with:

```bash
curl -X POST "http://localhost:8083/payment/simulate-failure?enabled=true"
curl -X POST http://localhost:8081/orders -H "Content-Type: application/json" -d '{"productId":"keyboard","quantity":1,"customerId":"bea"}'
curl -X POST "http://localhost:8083/payment/simulate-failure?enabled=false"
```

## Patterns

- **Outbox:** Order and Payment atomically persist business data and their event in Postgres. A one-second relay safely publishes pending events.
- **Atomic Redis reservation:** one Lua script compares, decrements, and records the order reservation. It prevents overselling and duplicate Kafka deliveries from decrementing twice.
- **Retry and Circuit Breaker:** Payment retries the simulated gateway twice. After 10 calls, the circuit opens at a 40% failure ratio and waits five seconds before probing again.
- **Kafka:** separates processing stages through independent consumer groups.

## Kubernetes with Helm

The charts deploy each application. Kafka, Redis, and Postgres must be available inside the cluster; set their hosts in the respective `values.yaml` files.

```bash
eval $(minikube docker-env)
docker build -t order-service:latest order-service
docker build -t inventory-service:latest inventory-service
docker build -t payment-service:latest payment-service
helm upgrade --install order-service helm/order-service
helm upgrade --install inventory-service helm/inventory-service
helm upgrade --install payment-service helm/payment-service
kubectl port-forward service/order-service 8081:8081
```
