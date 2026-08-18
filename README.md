# Mini e-commerce reactivo

Sistema de pedidos que evita vender unidades que ya no existen cuando llegan solicitudes simultáneas. Un pedido se confirma solo tras reservar stock y aprobar el pago; las fallas de pago terminan el pedido de forma consistente.

Consulta el [diagrama](docs/architecture.md). Está construido con Java 21, Quarkus, Mutiny, Kafka, Redis y Postgres.

## Ejecutar localmente

```bash
cd mini-ecommerce-reactive
docker compose up --build
```

Servicios: Order `http://localhost:8081`, Inventory `http://localhost:8082`, Payment `http://localhost:8083`, Kafka UI `http://localhost:8080`. Los Dockerfiles generan ejecutables nativos con Mandrel: las imágenes finales no contienen JVM. La primera compilación tarda más que el modo JVM porque debe compilar código nativo.

## Demostración

Inicializa stock y crea un pedido. Consulta varias veces hasta que el estado deje de ser `PENDING`.

```bash
curl -X POST "http://localhost:8082/inventory/keyboard/seed?qty=2"
curl -X POST http://localhost:8081/orders -H "Content-Type: application/json" -d '{"productId":"keyboard","quantity":1,"customerId":"ana"}'
curl http://localhost:8081/orders/ORDER_ID
```

Para demostrar falta de stock, pide `quantity: 3` con el stock anterior. Para forzar fallo de pago:

```bash
curl -X POST "http://localhost:8083/payment/simulate-failure?enabled=true"
curl -X POST http://localhost:8081/orders -H "Content-Type: application/json" -d '{"productId":"keyboard","quantity":1,"customerId":"bea"}'
curl -X POST "http://localhost:8083/payment/simulate-failure?enabled=false"
```

## Patrones

- **Outbox:** Order y Payment escriben el cambio de negocio y el evento en una transacción Postgres. Un relay cada segundo publica los eventos pendientes, evitando perder un evento después de confirmar la base de datos.
- **Reserva atómica Redis:** un script Lua compara, descuenta y registra la reserva por `orderId` en una operación indivisible. Así las solicitudes concurrentes no sobrevendan y los reintentos Kafka no duplican el descuento.
- **Retry y Circuit Breaker:** Payment reintenta dos veces el gateway simulado. Tras al menos 10 llamadas, abre el circuito si el 40% falla y espera 5 segundos antes de probar de nuevo.
- **Kafka:** desacopla las etapas y permite que cada servicio procese eventos con su propio grupo de consumidores.

## Kubernetes con Helm

Los charts despliegan cada aplicación; Kafka, Redis y Postgres deben estar disponibles dentro del cluster y sus hosts se ajustan en `values.yaml`.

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

Para detener el entorno local: `docker compose down -v`.
