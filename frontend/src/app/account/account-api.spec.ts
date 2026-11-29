import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AccountResponse } from '../api/model/account-response';
import { AccountApi } from './account-api';

describe('AccountApi', () => {
  let httpTesting: HttpTestingController;

  const accounts: AccountResponse[] = [
    { id: '0193a1b2-0000-7000-8000-000000000001', iban: 'LU359990000000000001', balance: 1234.5 },
  ];

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should load the accounts of the customer', async () => {
    const accountApi = TestBed.inject(AccountApi);
    const accountsResource = TestBed.runInInjectionContext(() => accountApi.list());
    TestBed.tick();

    httpTesting.expectOne({ method: 'GET', url: '/api/v1/accounts' }).flush(accounts);
    await TestBed.inject(ApplicationRef).whenStable();

    expect(accountsResource.value()).toEqual(accounts);
  });
});
