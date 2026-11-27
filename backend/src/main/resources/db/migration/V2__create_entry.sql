CREATE TABLE entry (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL REFERENCES account(id),
    amount NUMERIC(19,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX entry_account_id_idx ON entry (account_id);
