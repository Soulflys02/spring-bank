-- Resets the local database to known test data, linked to the users of keycloak/spring-bank-realm.json.
-- Run it once the back has applied its migrations:
--   docker compose exec -T postgres psql -U myuser -d mydatabase -v ON_ERROR_STOP=1 < backend/seed-local.sql
--
-- client     : Current account (24 operations, 3 pages), Savings account, Joint account (no operation)
-- backoffice : Current account, the other side of most transfers

BEGIN;

TRUNCATE entry, account, customer;

INSERT INTO customer (id, keycloak_id, first_name, last_name, email, created_at, updated_at)
VALUES
    ('01a2230c-5acd-79ef-9ad9-db0f15f94835', '2a7740c2-c074-4c4e-a324-41c5103e7175',
     'client', 'client', 'client@spring-bank.test', now() - interval '80 days', now() - interval '80 days'),
    ('01a2436a-0bd6-7083-bbfa-6821f306bcd6', '4c31f94c-cf62-4ba3-8e16-73c6a8937f1b',
     'Back', 'Office', 'backoffice@spring-bank.test', now() - interval '80 days', now() - interval '80 days');

-- IBANs built by IbanGenerator from the account numbers 1 to 4.
INSERT INTO account (id, customer_id, iban, name, balance, created_at)
VALUES
    ('01a2230c-5ae2-7933-81b2-e063e7cc97b8', '01a2230c-5acd-79ef-9ad9-db0f15f94835',
     'LU759990000000000001', 'Current account', 0, now() - interval '75 days'),
    ('01a2436a-0bf7-7191-8144-da9c74a7dd5d', '01a2436a-0bd6-7083-bbfa-6821f306bcd6',
     'LU489990000000000002', 'Current account', 0, now() - interval '80 days'),
    ('01a25635-c745-7b74-9e44-6980a39e8356', '01a2230c-5acd-79ef-9ad9-db0f15f94835',
     'LU219990000000000003', 'Savings account', 0, now() - interval '75 days'),
    ('01a25636-b930-7a14-b1c3-ddaaaf0a0453', '01a2230c-5acd-79ef-9ad9-db0f15f94835',
     'LU919990000000000004', 'Joint account', 0, now() - interval '4 days');

INSERT INTO entry (id, account_id, type, amount, counterparty_iban, created_at)
SELECT uuidv7(), account.id, 'DEPOSIT', deposit.amount, NULL, now() - deposit.ago
FROM (VALUES
    ('LU489990000000000002', 2000.00, interval '72 days'),
    ('LU759990000000000001', 1500.00, interval '70 days 2 hours'),
    ('LU219990000000000003', 1000.00, interval '69 days 5 hours'),
    ('LU759990000000000001', 200.00, interval '55 days 1 hour'),
    ('LU759990000000000001', 50.00, interval '45 days 6 hours'),
    ('LU759990000000000001', 1500.00, interval '40 days 2 hours'),
    ('LU759990000000000001', 75.50, interval '25 days 4 hours'),
    ('LU759990000000000001', 1500.00, interval '10 days 2 hours'),
    ('LU759990000000000001', 120.00, interval '3 days 7 hours')
) AS deposit (iban, amount, ago)
JOIN account ON account.iban = deposit.iban;

-- Each transfer writes both sides, each with the IBAN of the other account.
WITH transfer (from_iban, to_iban, amount, ago) AS (
    VALUES
        ('LU759990000000000001', 'LU219990000000000003', 400.00, interval '68 days 3 hours'),
        ('LU759990000000000001', 'LU489990000000000002', 250.00, interval '65 days 8 hours'),
        ('LU489990000000000002', 'LU759990000000000001', 150.00, interval '58 days 1 hour'),
        ('LU759990000000000001', 'LU489990000000000002', 89.90, interval '50 days 4 hours'),
        ('LU759990000000000001', 'LU219990000000000003', 400.00, interval '38 days 3 hours'),
        ('LU759990000000000001', 'LU489990000000000002', 45.00, interval '33 days 9 hours'),
        ('LU489990000000000002', 'LU759990000000000001', 80.00, interval '30 days 2 hours'),
        ('LU219990000000000003', 'LU759990000000000001', 100.00, interval '22 days 5 hours'),
        ('LU759990000000000001', 'LU489990000000000002', 300.00, interval '20 days 1 hour'),
        ('LU489990000000000002', 'LU759990000000000001', 220.00, interval '15 days 6 hours'),
        ('LU759990000000000001', 'LU489990000000000002', 18.20, interval '12 days 3 hours'),
        ('LU759990000000000001', 'LU219990000000000003', 400.00, interval '9 days 2 hours'),
        ('LU759990000000000001', 'LU489990000000000002', 60.00, interval '8 days 8 hours'),
        ('LU489990000000000002', 'LU759990000000000001', 65.00, interval '5 days 4 hours'),
        ('LU759990000000000001', 'LU489990000000000002', 35.00, interval '2 days 4 hours'),
        ('LU489990000000000002', 'LU759990000000000001', 40.00, interval '1 day 3 hours'),
        ('LU759990000000000001', 'LU489990000000000002', 12.50, interval '5 hours')
)
INSERT INTO entry (id, account_id, type, amount, counterparty_iban, created_at)
SELECT uuidv7(), sender.id, 'TRANSFER', -transfer.amount, transfer.to_iban, now() - transfer.ago
FROM transfer JOIN account sender ON sender.iban = transfer.from_iban
UNION ALL
SELECT uuidv7(), receiver.id, 'TRANSFER', transfer.amount, transfer.from_iban, now() - transfer.ago
FROM transfer JOIN account receiver ON receiver.iban = transfer.to_iban;

UPDATE account
SET balance = (SELECT COALESCE(SUM(entry.amount), 0) FROM entry WHERE entry.account_id = account.id);

-- The next opened account gets number 5.
SELECT setval('account_number_seq', 4);

COMMIT;
