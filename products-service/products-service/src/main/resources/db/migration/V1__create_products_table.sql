CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE products (
    id          UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    sku         VARCHAR(100)    NOT NULL UNIQUE,
    name        VARCHAR(255)    NOT NULL,
    price       NUMERIC(19, 4)  NOT NULL CHECK (price >= 0),
    status      VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    version     BIGINT          NOT NULL DEFAULT 0,

    CONSTRAINT chk_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_products_sku    ON products (sku);
CREATE INDEX idx_products_status ON products (status);
CREATE INDEX idx_products_price  ON products (price);