import { resource } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AccountApi } from './account-api';
import { AccountDetail } from './account-detail/account-detail';
import routes from './account.routes';

describe('account routes', () => {
  const accountId = '0193a1b2-0000-7000-8000-000000000001';

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        {
          provide: AccountApi,
          useValue: { get: () => resource({ loader: () => new Promise(() => {}) }) },
        },
      ],
    });
  });

  it('opens the account page with the id from the URL', async () => {
    const harness = await RouterTestingHarness.create();

    const accountDetail = await harness.navigateByUrl(`/accounts/${accountId}`, AccountDetail);

    expect(accountDetail.id()).toBe(accountId);
  });
});
