ALTER TABLE repair_orders
    ADD COLUMN IF NOT EXISTS commercial_price NUMERIC(10, 2),
    ADD COLUMN IF NOT EXISTS completed_at TIMESTAMP;