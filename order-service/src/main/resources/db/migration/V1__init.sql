CREATE TABLE orders (
    id            BIGSERIAL PRIMARY KEY,
    customer_id   VARCHAR(64)    NOT NULL,
    total_amount  NUMERIC(12,2)  NOT NULL,
    currency      CHAR(3)        NOT NULL,
    status        VARCHAR(32)    NOT NULL,
    payment_id    UUID,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE TABLE order_items (
    id          BIGSERIAL PRIMARY KEY,
    order_id    BIGINT        NOT NULL REFERENCES orders(id),
    sku         VARCHAR(64)   NOT NULL,
    quantity    INT           NOT NULL CHECK (quantity > 0),
    unit_price  NUMERIC(12,2) NOT NULL
);

CREATE INDEX idx_orders_customer ON orders(customer_id);
