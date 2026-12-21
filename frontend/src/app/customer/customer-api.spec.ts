import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { CustomerApi } from './customer-api';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { firstValueFrom } from 'rxjs';
import { CustomerResponse } from '../api';
import { HANDLED_ERROR_STATUSES } from '../core/error-interceptor';

describe('CustomerApi', () => {
  let service: CustomerApi;
  let httpTesting: HttpTestingController;

  const customer: CustomerResponse = {
    firstName: 'Ada',
    lastName: 'Lovelace',
    email: 'ada.lovelace@example.com',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    httpTesting = TestBed.inject(HttpTestingController);
    service = TestBed.inject(CustomerApi);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should fetch the current customer', async () => {
    const me$ = service.getMe();
    const mePromise = firstValueFrom(me$);

    const req = httpTesting.expectOne({ method: 'GET', url: '/api/v1/customers/me' });
    req.flush(customer);

    expect(req.request.context.get(HANDLED_ERROR_STATUSES)).toEqual([404]);
    expect(await mePromise).toEqual(customer);
  });

  it('should create the current customer', async () => {
    const create$ = service.create();
    const createPromise = firstValueFrom(create$);

    const req = httpTesting.expectOne({ method: 'POST', url: '/api/v1/customers' });
    req.flush(customer);

    expect(req.request.body).toBeNull();
    expect(await createPromise).toEqual(customer);
  });

  it('should load the profile of the current customer', async () => {
    const profileResource = TestBed.runInInjectionContext(() => service.profile());
    TestBed.tick();

    httpTesting.expectOne({ method: 'GET', url: '/api/v1/customers/me' }).flush(customer);
    await TestBed.inject(ApplicationRef).whenStable();

    expect(profileResource.value()).toEqual(customer);
  });

  it('should close the current customer', async () => {
    const closePromise = firstValueFrom(service.close());

    httpTesting.expectOne({ method: 'DELETE', url: '/api/v1/customers/me' }).flush(null);

    expect(await closePromise).toBeNull();
  });
});
