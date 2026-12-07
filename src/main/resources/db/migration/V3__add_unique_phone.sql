DO $$
    BEGIN
        IF NOT EXISTS (
            SELECT 1 FROM pg_constraint WHERE conname = 'uq_clients_phone'
        ) THEN
            ALTER TABLE clients ADD CONSTRAINT uq_clients_phone UNIQUE (phone);
        END IF;
    END $$;