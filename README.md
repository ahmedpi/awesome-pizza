# Awesome Pizza - Order Management API

REST API for managing customer orders and kitchen queue workflow for **Awesome Pizza** (Iteration 1 - backend service without UI or user registration).

## Tech Stack

- Java 21
- Spring Boot 4.2.0 (Spring Web, Spring Data JPA, Bean Validation)
- H2 in-memory database with Flyway migrations
- JUnit 6, Mockito

## Order Lifecycle

Orders move sequentially through four states:

`PENDING` -> `IN_PREPARATION` -> `READY` -> `COMPLETED`

- **Single active order rule**: Only one order can be in `IN_PREPARATION` at a time. Trying to start a second order while one is already in preparation returns `409 Conflict`.
- **State validation**: Backward or skipped transitions (such as `PENDING` -> `READY` or `COMPLETED` -> `IN_PREPARATION`) are rejected with `409 Conflict`.
- **Concurrency**: `Order` uses `@Version` optimistic locking, and status transitions execute with `Isolation.SERIALIZABLE`.

## Design Notes & Trade-offs

- **Internal UUIDs vs. public `orderCode`**: Entities use `UUID` primary keys internally while exposing a short `ORD-XXXXXXXX` code on the API. Since Iteration 1 has no user accounts or login, non-sequential codes prevent customers from guessing or enumerating other people's orders while keeping tracking codes easy to read.
- **Single-active-order concurrency**: Transitions to `IN_PREPARATION` acquire a `PESSIMISTIC_WRITE` lock (`SELECT ... FOR UPDATE` ordered by `id`) across active and pending orders inside a `@Transactional` boundary, serializing concurrent kitchen requests without deadlocks and returning `409 Conflict` if an order is already in progress.
- **State transitions inside the domain model**: Allowed transitions (`PENDING` -> `IN_PREPARATION` -> `READY` -> `COMPLETED`) live directly on `Order` rather than in `OrderService`, keeping state rules in one place and easy to cover with plain unit tests.
- **Price snapshots on order items**: `OrderItem` copies the pizza price at the time the order is placed instead of reading from `Pizza` dynamically, so later menu price updates don't alter past orders.
- **Schema management**: Tables and seed data are managed through Flyway migrations (`V1__init_schema.sql`, `V2__seed_pizzas.sql`) with `ddl-auto: validate` rather than letting Hibernate auto-generate the schema.

## API Endpoints

Base URL: `/api/v1`

### Menu (`/api/v1/pizzas`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/v1/pizzas` | List all available pizzas |
| `POST` | `/api/v1/pizzas` | Add a new pizza to the menu |

### Orders (`/api/v1/orders`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/orders` | Create a new order (returns a `orderCode`) |
| `GET` | `/api/v1/orders/{orderCode}` | Get order details and current status |
| `GET` | `/api/v1/orders` | List orders sorted by creation time (`createdAt ASC`), optional `?status=` filter |
| `PATCH` | `/api/v1/orders/{orderCode}/status` | Update order status (`IN_PREPARATION`, `READY`, `COMPLETED`) |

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

Take an order in charge:

```bash
curl -X PATCH http://localhost:8080/api/v1/orders/ORD-A1B2C3D4/status \
  -H "Content-Type: application/json" \
  -d '{ "status": "IN_PREPARATION" }'
```

## Running the Project

Run unit tests:

```bash
./mvnw test
```

Start the application:

```bash
./mvnw spring-boot:run
```

The service runs on `http://localhost:8080` and seeds an initial pizza menu via Flyway on startup.
