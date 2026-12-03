import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AccountResponse } from '../api';
import { AccountApi } from './account-api';
import { firstValueFrom } from 'rxjs';

describe('AccountApi', () => {
  let service: AccountApi;
  let httpTesting: HttpTestingController;

  const accounts: AccountResponse[] = [
    { id: '0193a1b2-0000-7000-8000-000000000001', iban: 'LU359990000000000001', balance: 1234.5 },
  ];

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

  it('should send the deposit and return the updated account', async () => {
    const updatedAccount: AccountResponse = { ...accounts[0], balance: 1335 };
    const deposit$ = service.deposit(accounts[0].id, { amount: 100.5 });
    const depositPromise = firstValueFrom(deposit$);

    const req = httpTesting.expectOne({
      method: 'POST',
      url: `/api/v1/accounts/${accounts[0].id}/deposits`,
    });
    req.flush(updatedAccount);

    expect(req.request.body).toEqual({ amount: 100.5 });
    expect(await depositPromise).toEqual(updatedAccount);
  });
});
