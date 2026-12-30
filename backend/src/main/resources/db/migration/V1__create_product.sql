-- The increment matches the Hibernate allocation size, which enables batched inserts.
CREATE SEQUENCE product_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE product (
    id            BIGINT         PRIMARY KEY,
    sku           VARCHAR(100)   NOT NULL,
    name          VARCHAR(255)   NOT NULL,
    category      VARCHAR(100)   NOT NULL,
    purchase_date DATE           NOT NULL,
    unit_price    NUMERIC(15, 2) NOT NULL CHECK (unit_price >= 0),
    quantity      INTEGER        NOT NULL CHECK (quantity >= 0),
    CONSTRAINT uk_product_sku_purchase_date UNIQUE (sku, purchase_date)
);

CREATE INDEX idx_product_purchase_date ON product (purchase_date);
