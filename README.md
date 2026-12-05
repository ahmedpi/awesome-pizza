# Awesome Pizza - Order Management API

REST API for managing customer orders and kitchen queue workflow for **Awesome Pizza** (Iteration 1 - backend service without UI or user registration).

## Tech Stack

- Java 21
- Spring Boot 3.x (Spring Web, Spring Data JPA, Bean Validation)
- H2 in-memory database with Flyway migrations
- JUnit 5, Mockito

## Order Lifecycle

Orders move sequentially through four states:

`PENDING` -> `IN_PREPARATION` -> `READY` -> `COMPLETED`

- **Single active order rule**: Only one order can be in `IN_PREPARATION` at a time. Trying to start a second order while one is already in preparation returns `409 Conflict`.
- **State validation**: Backward or skipped transitions (such as `PENDING` -> `READY` or `COMPLETED` -> `IN_PREPARATION`) are rejected with `409 Conflict`.
- **Concurrency**: `Order` uses `@Version` optimistic locking, and status transitions execute with `Isolation.SERIALIZABLE`.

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

----
## Implementation Progress (Personal Tracker — Remove Before Final Push)

### Completed
- [x] Project setup (Spring Initializr, Java 21, Maven, package structure)
- [x] Domain entities & state machine (`Pizza`, `Order`, `OrderItem`, `OrderStatus`)
- [x] Request & response DTO records (`OrderRequest`, `OrderResponse`, `OrderItemRequest`, `OrderItemResponse`, `PizzaRequest`, `PizzaResponse`, `UpdateOrderStatusRequest`)
- [x] Repository interfaces (`OrderRepository`, `PizzaRepository`)
- [x] Initial exception handling (`InvalidOrderStateTransitionException`, `GlobalExceptionHandler`)

### Remaining
- [ ] Service layer (`PizzaService`, `OrderService`) + remaining domain exceptions (`OrderNotFoundException`, `PizzaNotFoundException`, `OrderAlreadyInProgressException`, `DuplicatePizzaException`, `PizzaUnavailableException`)
- [ ] REST controllers (`PizzaController`, `OrderController`)
- [ ] `application.yml` configuration + Flyway SQL migrations (`V1__init_schema.sql`, `V2__seed_pizzas.sql`)
- [ ] Unit tests (`OrderTest`, `OrderServiceTest`, `PizzaServiceTest`)
- [ ] Final manual smoke test + cleanup (remove `HELP.md` and this tracker section)