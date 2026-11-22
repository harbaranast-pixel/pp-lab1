ALTER TABLE repair_orders
    ADD COLUMN commercial_price NUMERIC(10, 2),
    ADD COLUMN completed_at TIMESTAMP;
