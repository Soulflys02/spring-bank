# End-to-end tests

These tests drive the whole app in a real browser, with [Playwright](https://playwright.dev/docs/intro): frontend, backend, database and Keycloak.

## Run the tests

You need the same tools as the app: Java, Node and Docker, running.

Install the dependencies and the browser once:

```bash
cd e2e
npm ci
npx playwright install chromium
```

Stop the development app first, because the tests use the same ports. Then:

| Command           | What it does                                                  |
| ----------------- | ------------------------------------------------------------- |
| `npm test`        | Runs the tests in the terminal                                |
| `npm run test:ui` | Opens the Playwright interface, to follow a test step by step |

Playwright starts the backend and the frontend itself. The database and Keycloak start from scratch in their own containers, removed at the end, so your development data is never touched.

If a run is stopped abruptly, its containers may remain. Remove them with:

```bash
docker compose -p spring-bank-e2e down --volumes
```

## When to write one

An end-to-end test is slow and can fail for many reasons, so most behaviours are tested elsewhere:

| What you want to check                                                            | Where           |
| --------------------------------------------------------------------------------- | --------------- |
| A rule: a calculation, an access right, an error case                             | Backend test    |
| A page: what it shows, a form, a message                                          | Frontend test   |
| A journey that only works if the frontend, the backend and Keycloak work together | End-to-end test |

Before adding one, ask: **which connection does it check that no other test can see?** If there is no clear answer, write a backend or a frontend test instead.

For example, the backend tests already check that a transfer is refused when the balance is too low, so no end-to-end test repeats it. But they replace Keycloak with a fake one, so only an end-to-end test can check that a customer who closed their account can no longer sign in.

## How to write one

- **Extend an existing journey** when the new check fits in it, rather than adding a test.
- **Create customers with `register`.** Each one gets a unique username, so a test never depends on the data of another.
- **Split the journey with `test.step`**, so the report names the step that failed.
- **Find elements by their role or label**, as a user would.
- **Wait for something visible** with `await expect(...)`, never for a fixed time.
