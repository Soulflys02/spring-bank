import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { resource } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { provideRouter } from '@angular/router';
import Keycloak from 'keycloak-js';
import type { Mock } from 'vitest';
import { CustomerResponse } from '../../api';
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

  beforeEach(async () => {
    keycloak = { login: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        {
          provide: CustomerApi,
          useValue: { profile: () => resource({ loader: () => Promise.resolve(customer) }) },
        },
        { provide: Keycloak, useValue: keycloak },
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
});
