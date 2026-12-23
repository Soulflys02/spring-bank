# Spring Bank

[![Backend](https://github.com/Soulflys02/spring-bank/actions/workflows/backend.yml/badge.svg)](https://github.com/Soulflys02/spring-bank/actions/workflows/backend.yml)
[![Frontend](https://github.com/Soulflys02/spring-bank/actions/workflows/frontend.yml/badge.svg)](https://github.com/Soulflys02/spring-bank/actions/workflows/frontend.yml)
[![End-to-end](https://github.com/Soulflys02/spring-bank/actions/workflows/e2e.yml/badge.svg)](https://github.com/Soulflys02/spring-bank/actions/workflows/e2e.yml)

A fictional online bank, built as a learning project. Customers open accounts, deposit money and send transfers, and every movement is recorded in a double-entry ledger.

> Spring Bank is not a real bank and is not affiliated with any existing bank.

## Stack

- **Backend:** Java 25, Spring Boot 4.1, Spring Data JPA, Flyway, PostgreSQL
- **Frontend:** Angular 22, Angular Material
- **Authentication:** Keycloak 26
- **Tests:** JUnit 5, Testcontainers, Vitest, Playwright

## Status

Work in progress. Features are built one at a time, following the customer journey: sign up, open an account, check the balance, deposit, transfer.

## Getting started

### Prerequisites

- Java 25
- Docker, running
- Node 24 (an `.nvmrc` file is provided for nvm)

### Backend

```bash
cd backend
./mvnw spring-boot:run
```

Spring Boot starts PostgreSQL and Keycloak through Docker Compose, using `compose.yaml` at the repository root. The API listens on http://localhost:8080.

The API documentation is available at http://localhost:8080/swagger-ui.html. Every other endpoint requires a Keycloak access token: click Authorize in Swagger UI and log in with a test account.

### Frontend

```bash
cd frontend
nvm use
npm install
npm start
```

The app runs on http://localhost:4200 and sends you straight to the Keycloak login page, so start the backend first: it is the one that starts Keycloak. Calls to `/api` are proxied to the backend and carry the access token.

### End-to-end tests

A few Playwright tests check the main customer journeys on the whole app. See [e2e/README.md](e2e/README.md) to run them, and to know when to write one.

### Keycloak

The admin console runs on http://localhost:8081 (`admin` / `admin`). On first start, Keycloak imports the `spring-bank` realm from `keycloak/spring-bank-realm.json`.

Test accounts:

| Username | Password | Who |
|---|---|---|
| `emma` | `emma` | Employee of a bakery, with a current account, savings and six months of operations |
| `sophie` | `sophie` | Owner of the bakery, with business accounts and a personal one |
| `marc` | `marc` | Employee of the bakery and Emma's landlord |
| `nora` | `nora` | New customer, with no operation yet |

Their accounts are empty until you load the demo data. Once the backend is running, from the repository root:

```bash
docker compose exec -T postgres psql -U myuser -d mydatabase -v ON_ERROR_STOP=1 < backend/seed-data.sql
```

The same command resets the data at any time. It erases everything else in the local database.

When a customer closes their account, the backend deletes their Keycloak user through the Admin REST API, as the `spring-bank-back` client (a service account with the `manage-users` role and the `kc-admin-api` client scope, which Keycloak requires for the Admin REST API). Its local development secret is in the realm file and is the default in `application.yaml`; set `KEYCLOAK_BACK_CLIENT_SECRET` to use another one.

After changing the realm in the admin console, export it back into the repository and commit the file:

```bash
docker compose exec keycloak /opt/keycloak/bin/kc.sh export --dir /opt/keycloak/data/import --realm spring-bank --users realm_file
```

To start again from the exported file, remove the containers and their data with `docker compose down -v`.

## Project structure

```
spring-bank/
├── backend/       Spring Boot API
├── e2e/           End-to-end tests (Playwright)
├── frontend/      Angular app
├── keycloak/      Exported Keycloak realm
└── compose.yaml   Local services (PostgreSQL, Keycloak)
```
