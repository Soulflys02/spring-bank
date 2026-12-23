import { expect, type Page, test } from '@playwright/test';

async function register(page: Page, firstName: string) {
  // Unique, so that several tests can use the same first name
  const username = `${firstName}-${crypto.randomUUID()}`;

  await page.goto('/');
  await page.getByRole('link', { name: 'Register' }).click();
  await page.getByLabel('Username').fill(username);
  await page.getByRole('textbox', { name: 'Password', exact: true }).fill('password');
  await page.getByRole('textbox', { name: 'Confirm password' }).fill('password');
  await page.getByLabel('Email').fill(`${username}@spring-bank.test`);
  await page.getByLabel('First name').fill(firstName);
  await page.getByLabel('Last name').fill('Test');
  await page.getByRole('button', { name: 'Register' }).click();
  // After registration, the user should be redirected to the dashboard and see their name in the UI
  await expect(page.getByRole('button', { name: `${firstName} Test` })).toBeVisible();

  return username;
}

test('customers send money to each other', async ({ browser }) => {
  // Two separate sessions
  const alice = await browser.newPage();
  const bob = await browser.newPage();

  await test.step('Alice and Bob register', async () => {
    await register(alice, 'Alice');
    await register(bob, 'Bob');
  });

  await test.step('Alice deposits 100 euros', async () => {
    await alice.getByRole('button', { name: 'Deposit' }).click();
    await alice.getByLabel('Amount').fill('100');
    await alice.getByRole('dialog').getByRole('button', { name: 'Deposit' }).click();
    await expect(alice.getByRole('row', { name: 'Current account' })).toContainText('€100.00');
  });

  await test.step('Alice sends 30 euros to Bob', async () => {
    const bobIban = await bob.getByRole('cell', { name: /^LU/ }).innerText();
    await alice.getByRole('button', { name: 'New transfer' }).click();
    await alice.getByLabel('Beneficiary IBAN').fill(bobIban);
    await alice.getByLabel('Amount').fill('30');
    await alice.getByRole('dialog').getByRole('button', { name: 'Transfer' }).click();
    await expect(alice.getByRole('row', { name: 'Current account' })).toContainText('€70.00');
  });

  await test.step('Bob receives them', async () => {
    await bob.reload();
    await expect(bob.getByRole('row', { name: 'Current account' })).toContainText('€30.00');
  });
});

test('a customer changes their name, then closes their account', async ({ page }) => {
  const username = await register(page, 'Carla');

  await test.step('Carla changes her first name in Keycloak', async () => {
    await page.getByRole('button', { name: 'Carla Test' }).click();
    await page.getByRole('menuitem', { name: 'My profile' }).click();
    await page.getByRole('button', { name: 'Edit my details' }).click();
    await page.getByLabel('First name').fill('Caroline');
    await page.getByRole('button', { name: 'Submit' }).click();
    await expect(page.getByRole('definition').filter({ hasText: 'Caroline' })).toBeVisible();
  });

  await test.step('She closes her customer account', async () => {
    await page.getByRole('button', { name: 'Close my customer account' }).click();
    await page
      .getByRole('dialog')
      .getByRole('button', { name: 'Close my customer account' })
      .click();
    await expect(page.getByText('Your customer account is closed.')).toBeVisible();
  });

  await test.step('She can no longer sign in', async () => {
    await page.getByRole('button', { name: 'Back to sign in' }).click();
    await page.getByLabel('Username or email').fill(username);
    await page.getByRole('textbox', { name: 'Password' }).fill('password');
    await page.getByRole('button', { name: 'Sign In' }).click();
    await expect(page.getByText('Invalid username or password.')).toBeVisible();
  });
});
