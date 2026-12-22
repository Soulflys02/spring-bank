import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApplicationRef, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AccountResponse, PagedModelEntryResponse } from '../api';
import { HANDLED_ERROR_STATUSES } from '../core/error-interceptor';
import { AccountApi } from './account-api';
import { firstValueFrom } from 'rxjs';

describe('AccountApi', () => {
  let service: AccountApi;
  let httpTesting: HttpTestingController;

  const accounts: AccountResponse[] = [
    {
      id: '0193a1b2-0000-7000-8000-000000000001',
      name: 'Current account',
      iban: 'LU359990000000000001',
      balance: 1234.5,
    },
  ];

  const idempotencyKey = '7f3c2a10-5b4e-4c8d-9a61-2e0f4b7d8c93';

  const entries: PagedModelEntryResponse = {
    content: [
      {
        id: '0193a1b2-0000-7000-8000-000000000012',
        type: 'TRANSFER',
        amount: -50,
        counterpartyIban: 'LU089990000000000002',
        createdAt: '2026-12-02T12:00:00Z',
      },
      {
        id: '0193a1b2-0000-7000-8000-000000000011',
        type: 'DEPOSIT',
        amount: 100,
        createdAt: '2026-12-01T12:00:00Z',
      },
    ],
    page: { size: 10, number: 1, totalElements: 12, totalPages: 2 },
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    httpTesting = TestBed.inject(HttpTestingController);
    service = TestBed.inject(AccountApi);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should load the accounts of the customer', async () => {
    const accountsResource = TestBed.runInInjectionContext(() => service.list());
    TestBed.tick();

    httpTesting.expectOne({ method: 'GET', url: '/api/v1/accounts' }).flush(accounts);
    await TestBed.inject(ApplicationRef).whenStable();

    expect(accountsResource.value()).toEqual(accounts);
  });

  it('should send the deposit with its idempotency key and return the updated account', async () => {
    const updatedAccount: AccountResponse = { ...accounts[0], balance: 1335 };
    const deposit$ = service.deposit(accounts[0].id, { amount: 100.5 }, idempotencyKey);
    const depositPromise = firstValueFrom(deposit$);

    const req = httpTesting.expectOne({
      method: 'POST',
      url: `/api/v1/accounts/${accounts[0].id}/deposits`,
    });
    req.flush(updatedAccount);

    expect(req.request.body).toEqual({ amount: 100.5 });
    expect(req.request.headers.get('Idempotency-Key')).toBe(idempotencyKey);
    expect(await depositPromise).toEqual(updatedAccount);
  });

  it('should send the transfer with its idempotency key and return the updated debited account', async () => {
    const updatedAccount: AccountResponse = { ...accounts[0], balance: 1134.5 };
    const transferPromise = firstValueFrom(
      service.transfer(
        accounts[0].id,
        { toIban: 'LU089990000000000002', amount: 100 },
        idempotencyKey,
      ),
    );

    const req = httpTesting.expectOne({
      method: 'POST',
      url: `/api/v1/accounts/${accounts[0].id}/transfers`,
    });
    req.flush(updatedAccount);

    expect(req.request.body).toEqual({ toIban: 'LU089990000000000002', amount: 100 });
    expect(req.request.headers.get('Idempotency-Key')).toBe(idempotencyKey);
    expect(await transferPromise).toEqual(updatedAccount);
  });

  it('should open an account and return it', async () => {
    const openedAccount: AccountResponse = {
      id: '0193a1b2-0000-7000-8000-000000000003',
      name: 'Savings account',
      iban: 'LU629990000000000003',
      balance: 0,
    };
    const openAccount$ = service.openAccount({ name: 'Savings account' });
    const openAccountPromise = firstValueFrom(openAccount$);

    const req = httpTesting.expectOne({ method: 'POST', url: '/api/v1/accounts' });
    req.flush(openedAccount);

    expect(req.request.body).toEqual({ name: 'Savings account' });
    expect(await openAccountPromise).toEqual(openedAccount);
  });

  it('should rename the account and return it', async () => {
    const renamedAccount: AccountResponse = { ...accounts[0], name: 'Holidays' };
    const renamePromise = firstValueFrom(
      service.renameAccount(accounts[0].id, { name: 'Holidays' }),
    );

    const req = httpTesting.expectOne({
      method: 'PATCH',
      url: `/api/v1/accounts/${accounts[0].id}`,
    });
    req.flush(renamedAccount);

    expect(req.request.body).toEqual({ name: 'Holidays' });
    expect(await renamePromise).toEqual(renamedAccount);
  });

  it('should close the account', async () => {
    const closePromise = firstValueFrom(service.closeAccount(accounts[0].id));

    httpTesting
      .expectOne({ method: 'DELETE', url: `/api/v1/accounts/${accounts[0].id}` })
      .flush(null, { status: 204, statusText: 'No Content' });

    await closePromise;
  });

  it('should get the account with the given id', async () => {
    const accountResource = TestBed.runInInjectionContext(() => service.get(() => accounts[0].id));
    TestBed.tick();

    const req = httpTesting.expectOne({
      method: 'GET',
      url: `/api/v1/accounts/${accounts[0].id}`,
    });
    req.flush(accounts[0]);
    await TestBed.inject(ApplicationRef).whenStable();

    expect(req.request.context.get(HANDLED_ERROR_STATUSES)).toEqual([404]);
    expect(accountResource.value()).toEqual(accounts[0]);
  });

  it('should load the requested page of entries of the account', async () => {
    const entriesResource = TestBed.runInInjectionContext(() =>
      service.getEntries(
        () => accounts[0].id,
        () => 1,
        () => 10,
      ),
    );
    TestBed.tick();

    httpTesting
      .expectOne({
        method: 'GET',
        url: `/api/v1/accounts/${accounts[0].id}/entries?page=1&size=10`,
      })
      .flush(entries);
    await TestBed.inject(ApplicationRef).whenStable();

    expect(entriesResource.value()).toEqual(entries);
  });

  it('should load the new page of entries when the page changes', async () => {
    const page = signal(0);
    TestBed.runInInjectionContext(() =>
      service.getEntries(
        () => accounts[0].id,
        page,
        () => 10,
      ),
    );
    TestBed.tick();
    httpTesting
      .expectOne(`/api/v1/accounts/${accounts[0].id}/entries?page=0&size=10`)
      .flush(entries);
    await TestBed.inject(ApplicationRef).whenStable();

    page.set(1);
    TestBed.tick();

    httpTesting.expectOne(`/api/v1/accounts/${accounts[0].id}/entries?page=1&size=10`);
  });

  it('should download the entries of the period as a file', async () => {
    const file = new Blob(['Date;Type;Counterparty IBAN;Amount;Balance\r\n']);
    const download = firstValueFrom(
      service.exportEntries(accounts[0].id, { from: '2026-12-10', to: '2026-12-22' }),
    );

    const req = httpTesting.expectOne({
      method: 'GET',
      url: `/api/v1/accounts/${accounts[0].id}/entries/export?from=2026-12-10&to=2026-12-22`,
    });
    expect(req.request.responseType).toBe('blob');
    req.flush(file);

    expect(await download).toBe(file);
  });
});
