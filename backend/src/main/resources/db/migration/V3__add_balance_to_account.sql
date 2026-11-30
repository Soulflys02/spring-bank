ALTER TABLE account ADD COLUMN balance NUMERIC(19,2) NOT NULL DEFAULT 0;

UPDATE account
SET balance = (
    SELECT COALESCE(SUM(entry.amount), 0)
    FROM entry
    WHERE entry.account_id = account.id
);
