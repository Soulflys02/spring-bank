-- Resets the database to the demo data, linked to the users of keycloak/spring-bank-realm.json.
-- Run it from the root of the repository, once the back has applied its migrations:
--   docker compose exec -T postgres psql -U myuser -d mydatabase -v ON_ERROR_STOP=1 < backend/seed-data.sql
--
-- emma   : employee of the bakery, the main demo customer
-- sophie : owner of the bakery, with its three accounts and a personal one
-- marc   : employee of the bakery, and Emma's landlord
-- nora   : new customer, with no operation yet
--
-- The dates follow the current one, so that the data always looks recent.

-- IBANs built by IbanGenerator from the account numbers 1 to 10
\set emma_current 'LU759990000000000001'
\set bakery_main 'LU489990000000000002'
\set emma_savings 'LU219990000000000003'
\set bakery_payroll 'LU919990000000000004'
\set marc_current 'LU649990000000000005'
\set emma_holidays 'LU379990000000000006'
\set bakery_taxes 'LU109990000000000007'
\set marc_rental 'LU809990000000000008'
\set sophie_personal 'LU539990000000000009'
\set nora_current 'LU269990000000000010'

BEGIN;

TRUNCATE entry, account, customer;

INSERT INTO customer (id, keycloak_id, first_name, last_name, email, created_at, updated_at)
SELECT uuidv7(), keycloak_id, first_name, last_name, email, created_at, created_at
FROM (VALUES
    ('6b0e2f5a-3c1d-4f7e-9a52-1d8c4e7b2f01', 'Emma', 'Weber', 'emma.weber@spring-bank.test',
     date_trunc('month', now()) - interval '6 months'),
    ('1e93a6c8-47bf-4d20-a6f1-9c7b5d2e6004', 'Sophie', 'Klein', 'sophie.klein@spring-bank.test',
     date_trunc('month', now()) - interval '6 months'),
    ('a47d9c36-58e2-4b1f-8c03-7f2e6a9d5b02', 'Marc', 'Hoffmann', 'marc.hoffmann@spring-bank.test',
     date_trunc('month', now()) - interval '6 months'),
    ('d2f81b74-9e05-4c6a-b7d8-3a5c0f1e8403', 'Nora', 'Schmit', 'nora.schmit@spring-bank.test',
     now() - interval '2 hours')
) AS new_customer (keycloak_id, first_name, last_name, email, created_at);

-- The accounts of a customer are listed in the order of their creation
INSERT INTO account (id, customer_id, iban, name, balance, created_at)
SELECT uuidv7(), customer.id, new_account.iban, new_account.name, 0, customer.created_at + new_account.after
FROM (VALUES
    ('Emma', :'emma_current', 'Current account', interval '0'),
    ('Emma', :'emma_savings', 'Savings account', interval '1 hour'),
    ('Emma', :'emma_holidays', 'Holidays', interval '2 hours'),
    ('Sophie', :'bakery_main', 'Bakery - Main', interval '0'),
    ('Sophie', :'bakery_payroll', 'Bakery - Payroll', interval '1 hour'),
    ('Sophie', :'bakery_taxes', 'Bakery - Taxes', interval '2 hours'),
    ('Sophie', :'sophie_personal', 'Personal account', interval '3 hours'),
    ('Marc', :'marc_current', 'Current account', interval '0'),
    ('Marc', :'marc_rental', 'Rental income', interval '1 hour'),
    ('Nora', :'nora_current', 'Current account', interval '0')
) AS new_account (first_name, iban, name, after)
JOIN customer ON customer.first_name = new_account.first_name;

INSERT INTO entry (id, account_id, type, amount, counterparty_iban, created_at)
SELECT uuidv7(), account.id, 'DEPOSIT', deposit.amount, NULL, deposit.made_at
FROM (
    -- What the customers brought when they opened their accounts
    SELECT iban, amount, date_trunc('month', now()) - interval '6 months' + interval '10 hours'
    FROM (VALUES
        (:'emma_current', 1850.00),
        (:'emma_savings', 3200.00),
        (:'bakery_main', 12000.00),
        (:'sophie_personal', 2400.00),
        (:'marc_current', 1420.00)
    ) AS opening (iban, amount)
    UNION ALL
    -- The takings of the bakery, every week
    SELECT :'bakery_main', 2350 + (week * 137 % 50) * 10.45,
           date_trunc('month', now()) - interval '6 months' + week * interval '7 days' + interval '17 hours 40 minutes'
    FROM generate_series(1, 27) AS week
    UNION ALL
    SELECT iban, amount, now() - ago
    FROM (VALUES
        (:'emma_current', 150.00, interval '131 days 3 hours'),
        (:'marc_current', 320.00, interval '96 days 5 hours'),
        (:'emma_current', 80.00, interval '73 days 2 hours'),
        (:'emma_current', 200.00, interval '19 days 6 hours')
    ) AS occasional (iban, amount, ago)
) AS deposit (iban, amount, made_at)
JOIN account ON account.iban = deposit.iban
WHERE deposit.made_at < now();

-- Each transfer writes both sides, each with the IBAN of the other account
WITH transfer (from_iban, to_iban, amount, made_at) AS (
    SELECT from_iban, to_iban, amount, month + after
    FROM generate_series(
        date_trunc('month', now()) - interval '6 months', date_trunc('month', now()), interval '1 month') AS month
    CROSS JOIN (VALUES
        -- Rent
        (:'emma_current', :'marc_rental', 950.00, interval '1 day 8 hours'),
        (:'marc_rental', :'marc_current', 600.00, interval '4 days 9 hours'),
        -- Taxes, then salaries
        (:'bakery_main', :'bakery_taxes', 1850.00, interval '9 days 14 hours'),
        (:'bakery_main', :'bakery_payroll', 5030.00, interval '24 days 9 hours'),
        (:'bakery_payroll', :'emma_current', 2650.00, interval '25 days 7 hours'),
        (:'bakery_payroll', :'marc_current', 2380.00, interval '25 days 7 hours 1 minute'),
        (:'bakery_main', :'sophie_personal', 3200.00, interval '25 days 8 hours'),
        -- Savings
        (:'emma_current', :'emma_savings', 700.00, interval '26 days 18 hours'),
        (:'emma_current', :'emma_holidays', 200.00, interval '26 days 18 hours 5 minutes')
    ) AS monthly (from_iban, to_iban, amount, after)
    UNION ALL
    SELECT from_iban, to_iban, amount, now() - ago
    FROM (VALUES
        (:'emma_current', :'bakery_main', 24.60, interval '148 days 3 hours'),
        (:'emma_current', :'marc_current', 45.00, interval '139 days 5 hours'),
        (:'marc_current', :'emma_current', 32.50, interval '124 days 2 hours'),
        (:'emma_current', :'bakery_main', 18.40, interval '117 days 7 hours'),
        (:'marc_current', :'bakery_main', 62.00, interval '109 days 4 hours'),
        (:'emma_current', :'sophie_personal', 120.00, interval '102 days 6 hours'),
        (:'emma_current', :'marc_current', 27.80, interval '88 days 3 hours'),
        (:'sophie_personal', :'emma_current', 60.00, interval '81 days 8 hours'),
        (:'emma_current', :'bakery_main', 38.90, interval '66 days 5 hours'),
        (:'emma_holidays', :'emma_current', 450.00, interval '58 days 4 hours'),
        (:'emma_current', :'marc_current', 210.00, interval '57 days 2 hours'),
        (:'marc_current', :'sophie_personal', 85.00, interval '49 days 7 hours'),
        (:'emma_current', :'bakery_main', 15.20, interval '43 days 3 hours'),
        (:'marc_current', :'emma_current', 74.30, interval '36 days 5 hours'),
        (:'sophie_personal', :'bakery_main', 1500.00, interval '32 days 6 hours'),
        (:'emma_current', :'bakery_main', 42.00, interval '24 days 4 hours'),
        (:'emma_current', :'marc_current', 36.50, interval '16 days 8 hours'),
        (:'emma_savings', :'emma_current', 300.00, interval '11 days 3 hours'),
        (:'emma_current', :'bakery_main', 21.70, interval '6 days 5 hours'),
        (:'marc_current', :'emma_current', 18.00, interval '3 days 2 hours'),
        (:'emma_current', :'bakery_main', 12.80, interval '5 hours')
    ) AS occasional (from_iban, to_iban, amount, ago)
)
INSERT INTO entry (id, account_id, type, amount, counterparty_iban, created_at)
SELECT uuidv7(), sender.id, 'TRANSFER', -transfer.amount, transfer.to_iban, transfer.made_at
FROM transfer JOIN account sender ON sender.iban = transfer.from_iban
WHERE transfer.made_at < now()
UNION ALL
SELECT uuidv7(), receiver.id, 'TRANSFER', transfer.amount, transfer.from_iban, transfer.made_at
FROM transfer JOIN account receiver ON receiver.iban = transfer.to_iban
WHERE transfer.made_at < now();

UPDATE account
SET balance = (SELECT COALESCE(SUM(entry.amount), 0) FROM entry WHERE entry.account_id = account.id);

-- The next opened account gets number 11
SELECT setval('account_number_seq', 10);

COMMIT;
