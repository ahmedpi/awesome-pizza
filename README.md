# Awesome Pizza - Order Management API

REST API for handling customer orders and the kitchen queue at **Awesome Pizza** (Iteration 1 - backend only, no user accounts).

## Tech Stack

- Java 21
- Spring Boot 4.2.0 (Spring Web, Spring Data JPA, Bean Validation)
- H2 in-memory database with Flyway migrations
- JUnit 6, Mockito
- Springdoc OpenAPI / Swagger UI

## Running the Project

Run tests:

```bash
./mvnw test
```

Start the application:

```bash
./mvnw spring-boot:run
```

The service runs on `http://localhost:8080` and seeds an initial pizza menu via Flyway on startup.

## API Documentation (Swagger UI)

Once the app is running, you can open the API docs in your browser:

- **Swagger UI**: http://localhost:8080/swagger-ui/index.html

## Order Lifecycle

Orders go through four states in order:

`PENDING` -> `IN_PREPARATION` -> `READY` -> `COMPLETED`

- **Single active order rule**: Only one order can be in `IN_PREPARATION` at a time. Trying to start a second order while one is already in preparation returns `409 Conflict`.
- **State validation**: Backward or skipped transitions (such as `PENDING` -> `READY` or `COMPLETED` -> `IN_PREPARATION`) are rejected with `409 Conflict`.
- **Concurrency**: Uses a `PESSIMISTIC_WRITE` lock when moving an order to `IN_PREPARATION` so two orders can't start at the same time, and `@Version` optimistic locking on `Order` to prevent concurrent overwrites on the same order (both return `409 Conflict`).

## Design Notes & Trade-offs

- **Internal UUID vs. public `orderCode`**: `Order` uses a `UUID` primary key internally while exposing a short `ORD-XXXXXXXX` tracking code on the order API.
- **Single-active-order concurrency**: Moving an order to `IN_PREPARATION` locks active and pending rows (`SELECT ... FOR UPDATE ordered by id`) inside a transaction. Ordering by `id` avoids deadlocks, and if another order is already in progress, the second request gets 409 Conflict.
- **State transitions inside the domain model**: Valid state transitions live directly inside the `Order` entity instead of `OrderService`, keeping the rules in one place.
- **Price snapshots on order items**: `OrderItem` copies the pizza price at the time the order is placed instead of reading from `Pizza` dynamically, so later menu price updates don't alter past orders.
- **Schema management**: Flyway manages the tables and initial menu (`V1__init_schema.sql`, `V2__seed_pizzas.sql`), with Hibernate set to `ddl-auto: validate`.

## API Endpoints

Base URL: `/api/v1`

### Pizzas (`/api/v1/pizzas`)

| Method | Endpoint | Description                                                                                |
| :--- | :--- |:-------------------------------------------------------------------------------------------|
| `GET` | `/api/v1/pizzas` | List pizzas (defaults to available only, supports optional `?available=true/false` filter) |
| `POST` | `/api/v1/pizzas` | Add a new pizza to the menu                                                                |

### Orders (`/api/v1/orders`)

| Method | Endpoint | Description                                                                       |
| :--- | :--- |:----------------------------------------------------------------------------------|
| `POST` | `/api/v1/orders` | Create a new order (returns an `orderCode`)                                       |
| `GET` | `/api/v1/orders/{orderCode}` | Get order details and current status                                              |
| `GET` | `/api/v1/orders` | List orders sorted by creation time (`createdAt ASC`), optional `?status=` filter |
| `PATCH` | `/api/v1/orders/{orderCode}/status` | Update order status (`IN_PREPARATION`, `READY`, `COMPLETED`)                      |

### Example Requests

Create an order:

```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "items": [
      { "pizzaId": "550e8400-e29b-41d4-a716-446655440000", "quantity": 2 },
      { "pizzaId": "550e8400-e29b-41d4-a716-446655440001", "quantity": 1 }
    ],
    "customerNote": "Well done"
  }'
```

Check order status:

```bash
curl http://localhost:8080/api/v1/orders/ORD-A1B2C3D4
```

List pending orders (pizzaiolo queue):

```bash
curl "http://localhost:8080/api/v1/orders?status=PENDING"
```

Start preparing an order:

```bash
curl -X PATCH http://localhost:8080/api/v1/orders/ORD-A1B2C3D4/status \
  -H "Content-Type: application/json" \
  -d '{ "status": "IN_PREPARATION" }'
```