import { resource } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import Keycloak from 'keycloak-js';
import { of } from 'rxjs';
import type { Mock } from 'vitest';
import { AccountApi } from './account/account-api';
import { CustomerResponse } from './api/model/customer-response';
import { routes } from './app.routes';
import { CustomerApi } from './customer/customer-api';
import { CustomerLayout } from './customer/customer-layout';

describe('routes', () => {
  let customerApi: { getMe: Mock; create: Mock };

  const customer: CustomerResponse = {
    firstName: 'Ada',
    lastName: 'Lovelace',
    email: 'Ada.Lovelace@example.com',
  };

  beforeEach(() => {
    customerApi = {
      getMe: vi.fn().mockReturnValue(of(customer)),
      create: vi.fn().mockReturnValue(of(customer)),
    };
    TestBed.configureTestingModule({
      providers: [
        { provide: CustomerApi, useValue: customerApi },
        { provide: AccountApi, useValue: { list: () => resource({ loader: async () => [] }) } },
        { provide: Keycloak, useValue: { tokenParsed: { name: 'Ada Lovelace' } } },
        provideRouter(routes),
      ],
    });
  });

  it('checks the customer before opening the customer space', async () => {
    const harness = await RouterTestingHarness.create();

    await harness.navigateByUrl('/', CustomerLayout);

    expect(customerApi.getMe).toHaveBeenCalledOnce();
  });
});
