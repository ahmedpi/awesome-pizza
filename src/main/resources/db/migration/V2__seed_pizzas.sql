CREATE TABLE IF NOT EXISTS pizzas (
    id UUID NOT NULL PRIMARY KEY,
    name VARCHAR(256) NOT NULL UNIQUE,
    description VARCHAR(256),
    price NUMERIC(10,2) NOT NULL,
    available BOOLEAN NOT NULL,
    version BIGINT NOT NULL
);

INSERT INTO pizzas (id, name, description, price, available, version)
VALUES
    ('550e8400-e29b-41d4-a716-446655440000', 'Margherita', 'Pomodoro, mozzarella, basilico', 7.50, true, 0),
    ('550e8400-e29b-41d4-a716-446655440001', 'Diavola', 'Pomodoro, mozzarella, salame piccante', 9.00, true, 0),
    ('550e8400-e29b-41d4-a716-446655440005', 'Tonno', 'Pomodoro, mozzarella, tonno, cipolla', 8.50, true, 0),
    ('550e8400-e29b-41d4-a716-446655440006', 'Mascarpone', 'Pomodoro, mozzarella, mascarpone', 10.50, true, 0),
    ('550e8400-e29b-41d4-a716-446655440002', 'Quattro Formaggi', 'Mozzarella, gorgonzola, fontina, parmigiano', 10.00, true, 0),
    ('550e8400-e29b-41d4-a716-446655440003', 'Capricciosa', 'Pomodoro, mozzarella, prosciutto cotto, funghi, carciofi, olive', 9.50, true, 0),
    ('550e8400-e29b-41d4-a716-446655440004', 'Tartufata', 'Mozzarella, funghi porcini, crema al tartufo', 12.50, false, 0);

