CREATE INDEX idx_products_sku_lower  ON products (LOWER(sku));
CREATE INDEX idx_products_name_lower ON products (LOWER(name));