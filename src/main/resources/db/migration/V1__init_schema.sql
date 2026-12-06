CREATE TABLE IF NOT EXISTS pizzas (
    id UUID NOT NULL PRIMARY KEY,
    name VARCHAR(256) NOT NULL UNIQUE,
    description VARCHAR(256),
    price NUMERIC(10,2) NOT NULL,
    available BOOLEAN NOT NULL,
    version BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS orders (
    id UUID NOT NULL PRIMARY KEY,
    order_code VARCHAR(16) NOT NULL UNIQUE,
    order_status VARCHAR(30) NOT NULL,
    customer_note VARCHAR(256),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL
);

CREATE INDEX idx_orders_status_created_at ON orders(order_status, created_at);

CREATE TABLE IF NOT EXISTS order_items (
    id UUID NOT NULL PRIMARY KEY,
    pizza_id UUID NOT NULL,
    order_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(10,2) NOT NULL,

    CONSTRAINT fk_pizza FOREIGN KEY(pizza_id) REFERENCES pizzas(id),
    CONSTRAINT fk_order FOREIGN KEY(order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE index idx_order_items_order_id ON order_items(order_id);