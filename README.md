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
      { "pizzaId": 1, "quantity": 2 },
      { "pizzaId": 2, "quantity": 1 }
    ],
    "customerNote": "Well done"
  }'
```

Check order status:

```bash
curl http://localhost:8080/api/v1/orders/AWP-8F3K
```

List pending orders (pizzaiolo queue):

```bash
curl "http://localhost:8080/api/v1/orders?status=PENDING"
```

Take an order in charge:

```bash
curl -X PATCH http://localhost:8080/api/v1/orders/AWP-8F3K/status \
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