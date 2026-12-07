CREATE UNIQUE INDEX IF NOT EXISTS uq_mechanic_in_progress
    ON repair_orders (mechanic_id)
    WHERE status = 'IN_PROGRESS';