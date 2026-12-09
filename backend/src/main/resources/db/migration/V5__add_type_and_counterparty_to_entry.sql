ALTER TABLE entry ADD COLUMN type VARCHAR(20);

UPDATE entry SET type = CASE WHEN amount < 0 THEN 'TRANSFER' ELSE 'DEPOSIT' END;

ALTER TABLE entry ALTER COLUMN type SET NOT NULL;

ALTER TABLE entry ADD COLUMN counterparty_iban VARCHAR(34);

DROP INDEX entry_account_id_idx;

CREATE INDEX entry_account_id_created_at_id_idx ON entry (account_id, created_at DESC, id DESC);
