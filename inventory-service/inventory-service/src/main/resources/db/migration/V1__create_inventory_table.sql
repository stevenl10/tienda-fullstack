CREATE TABLE inventory (
    id          UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id  UUID            NOT NULL UNIQUE,
    available   INTEGER         NOT NULL DEFAULT 0,
    reserved    INTEGER         NOT NULL DEFAULT 0,
    version     BIGINT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_available CHECK (available >= 0),
    CONSTRAINT chk_reserved  CHECK (reserved  >= 0)
);

CREATE INDEX idx_inventory_product_id ON inventory (product_id);

CREATE TABLE purchases (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id      UUID        NOT NULL,
    quantity        INTEGER     NOT NULL CHECK (quantity > 0),
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    status          VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_purchase_status CHECK (status IN ('COMPLETED', 'FAILED'))
);

CREATE INDEX idx_purchases_idempotency_key ON purchases (idempotency_key);
CREATE INDEX idx_purchases_product_id      ON purchases (product_id);