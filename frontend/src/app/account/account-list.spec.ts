import { resource } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AccountResponse } from '../api/model/account-response';
import { AccountApi } from './account-api';
import { AccountList } from './account-list';

describe('AccountList', () => {
  let loadAccounts: () => Promise<AccountResponse[]>;

  const accounts: AccountResponse[] = [
    { id: '0193a1b2-0000-7000-8000-000000000001', iban: 'LU359990000000000001', balance: 1234.5 },
    { id: '0193a1b2-0000-7000-8000-000000000002', iban: 'LU089990000000000002', balance: 0 },
  ];

  beforeEach(() => {
    loadAccounts = () => Promise.resolve(accounts);
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AccountApi,
          useValue: { list: () => resource({ loader: () => loadAccounts() }) },
        },
      ],
    });
  });

  it('should show each account with its IBAN and balance', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    const shownAccounts = fixture.nativeElement.querySelectorAll('[data-testid="account"]');
    expect(shownAccounts.length).toBe(2);
    expect(shownAccounts[0].textContent).toContain('LU359990000000000001');
    expect(shownAccounts[0].textContent).toContain('€1,234.50');
    expect(shownAccounts[1].textContent).toContain('LU089990000000000002');
    expect(shownAccounts[1].textContent).toContain('€0.00');
  });

  it('should mark the accounts as loading until they arrive', () => {
    loadAccounts = () => new Promise(() => {});
    const fixture = TestBed.createComponent(AccountList);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('should show no account when the accounts cannot be loaded', async () => {
    loadAccounts = () => Promise.reject(new Error('Internal Server Error'));
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelectorAll('[data-testid="account"]').length).toBe(0);
  });

  it('should explain that the accounts cannot be loaded', async () => {
    loadAccounts = () => Promise.reject(new Error('Internal Server Error'));
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Your accounts could not be loaded.');
  });

  it('should load the accounts again on retry', async () => {
    loadAccounts = () => Promise.reject(new Error('Internal Server Error'));
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    loadAccounts = () => Promise.resolve(accounts);
    fixture.nativeElement.querySelector('[data-testid="retry"]').click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelectorAll('[data-testid="account"]').length).toBe(2);
  });
});
