import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { resource, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatDialog } from '@angular/material/dialog';
import { provideRouter, Router } from '@angular/router';
import Keycloak from 'keycloak-js';
import { of } from 'rxjs';
import type { Mock } from 'vitest';
import { AccountApi } from '../../account/account-api';
import { AccountResponse, CustomerResponse } from '../../api';
import { CustomerApi } from '../customer-api';
import { CustomerProfile } from './customer-profile';

describe('CustomerProfile', () => {
  let fixture: ComponentFixture<CustomerProfile>;
  let keycloak: { login: Mock };

  const customer: CustomerResponse = {
    firstName: 'Ada',
    lastName: 'Lovelace',
    email: 'ada.lovelace@example.com',
  };
  const account: AccountResponse = {
    id: '0193a1b2-0000-7000-8000-000000000001',
    name: 'Current account',
    iban: 'LU359990000000000001',
    balance: 0,
  };
  const accounts = signal<AccountResponse[]>([]);
  const dialogStub = {
    open: vi.fn(),
  };

  beforeEach(async () => {
    keycloak = { login: vi.fn() };
    accounts.set([account]);
    dialogStub.open.mockReset();
    TestBed.configureTestingModule({
      providers: [
        {
          provide: CustomerApi,
          useValue: { profile: () => resource({ loader: () => Promise.resolve(customer) }) },
        },
        {
          provide: AccountApi,
          useValue: {
            list: () =>
              resource({ params: accounts, loader: ({ params }) => Promise.resolve(params) }),
          },
        },
        { provide: Keycloak, useValue: keycloak },
        { provide: MatDialog, useValue: dialogStub },
        provideRouter([]),
      ],
    });
    fixture = TestBed.createComponent(CustomerProfile);
    await fixture.whenStable();
  });

  it('should show the first name, last name and email of the customer', () => {
    expect(fixture.nativeElement.textContent).toContain('Ada');
    expect(fixture.nativeElement.textContent).toContain('Lovelace');
    expect(fixture.nativeElement.textContent).toContain('ada.lovelace@example.com');
  });

  it('should open the Keycloak form to edit the details, then come back to the profile', async () => {
    const loader = TestbedHarnessEnvironment.loader(fixture);

    await (await loader.getHarness(MatButtonHarness.with({ text: 'Edit my details' }))).click();

    expect(keycloak.login).toHaveBeenCalledWith({
      action: 'UPDATE_PROFILE',
      redirectUri: window.location.href,
    });
  });

  it('should open the Keycloak form to change the password, then come back to the profile', async () => {
    const loader = TestbedHarnessEnvironment.loader(fixture);

    await (await loader.getHarness(MatButtonHarness.with({ text: 'Change password' }))).click();

    expect(keycloak.login).toHaveBeenCalledWith({
      action: 'UPDATE_PASSWORD',
      redirectUri: window.location.href,
    });
  });

  it('should disable the closure and say why while an account still has money', async () => {
    accounts.set([account, { ...account, balance: 100 }]);
    await fixture.whenStable();
    const loader = TestbedHarnessEnvironment.loader(fixture);

    const closeButton = await loader.getHarness(
      MatButtonHarness.with({ text: 'Close my customer account' }),
    );

    expect(await closeButton.isDisabled()).toBe(true);
    expect(fixture.nativeElement.textContent).toContain(
      'The balance of all your accounts must be zero.',
    );
  });

  it('should go to the closed page once the customer account is closed', async () => {
    dialogStub.open.mockReturnValue({ afterClosed: () => of(true) });
    const navigateByUrl = vi.spyOn(TestBed.inject(Router), 'navigateByUrl');
    const loader = TestbedHarnessEnvironment.loader(fixture);

    await (
      await loader.getHarness(MatButtonHarness.with({ text: 'Close my customer account' }))
    ).click();

    expect(navigateByUrl).toHaveBeenCalledWith('/closed');
  });
});
