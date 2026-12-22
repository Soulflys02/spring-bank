import { Location } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { customerGuard } from './customer-guard';
import { Component } from '@angular/core';
import type { Mock } from 'vitest';
import { of, throwError } from 'rxjs';
import { CustomerResponse } from '../api';
import { RouterTestingHarness } from '@angular/router/testing';
import { CustomerApi } from './customer-api';
import { HttpErrorResponse } from '@angular/common/http';

@Component({ template: '<h1>Customer space</h1>' })
class CustomerSpace {}

@Component({ template: '<h1>Error page</h1>' })
class ErrorPage {}

describe('customerGuard', () => {
  let harness: RouterTestingHarness;
  let customerApi: { getMe: Mock; create: Mock };

  const customer: CustomerResponse = {
    firstName: 'Ada',
    lastName: 'Lovelace',
    email: 'Ada.Lovelace@example.com',
  };

  beforeEach(async () => {
    customerApi = {
      getMe: vi.fn().mockReturnValue(of(customer)),
      create: vi.fn().mockReturnValue(of(customer)),
    };
    TestBed.configureTestingModule({
      providers: [
        { provide: CustomerApi, useValue: customerApi },
        provideRouter([
          { path: 'customer', component: CustomerSpace, canActivate: [customerGuard] },
          { path: 'error', component: ErrorPage },
        ]),
      ],
    });
    harness = await RouterTestingHarness.create();
  });

  it('lets an existing customer through', async () => {
    await harness.navigateByUrl('/customer', CustomerSpace);

    expect(customerApi.getMe).toHaveBeenCalledOnce();
    expect(customerApi.create).not.toHaveBeenCalled();
    expect(harness.routeNativeElement?.textContent).toContain('Customer space');
  });

  it('creates a customer who does not exist yet', async () => {
    customerApi.getMe.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404, statusText: 'Not Found' })),
    );

    await harness.navigateByUrl('/customer', CustomerSpace);

    expect(customerApi.getMe).toHaveBeenCalledOnce();
    expect(customerApi.create).toHaveBeenCalledOnce();
    expect(harness.routeNativeElement?.textContent).toContain('Customer space');
  });

  it('shows the error page on another error, and keeps the requested address', async () => {
    customerApi.getMe.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 500, statusText: 'Internal Server Error' })),
    );

    await harness.navigateByUrl('/customer');

    expect(harness.routeNativeElement?.textContent).toContain('Error page');
    expect(TestBed.inject(Location).path()).toBe('/customer');
    expect(customerApi.getMe).toHaveBeenCalledOnce();
    expect(customerApi.create).not.toHaveBeenCalled();
  });

  it('shows the error page when the creation fails, and keeps the requested address', async () => {
    customerApi.getMe.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404, statusText: 'Not Found' })),
    );
    customerApi.create.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 500, statusText: 'Internal Server Error' })),
    );

    await harness.navigateByUrl('/customer');

    expect(harness.routeNativeElement?.textContent).toContain('Error page');
    expect(TestBed.inject(Location).path()).toBe('/customer');
    expect(customerApi.create).toHaveBeenCalledOnce();
  });
});
