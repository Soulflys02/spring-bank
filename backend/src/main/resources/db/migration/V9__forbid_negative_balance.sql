-- Account.debit() already refuses it with a clear message: this protects the balance from any other write
ALTER TABLE account ADD CONSTRAINT account_balance_not_negative CHECK (balance >= 0);
