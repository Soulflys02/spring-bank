ALTER TABLE entry ADD COLUMN idempotency_key UUID;

CREATE UNIQUE INDEX entry_account_id_idempotency_key_idx ON entry (account_id, idempotency_key);
