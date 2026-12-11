import { resource } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AccountResponse } from '../../api';
import { AccountApi } from '../account-api';
import { AccountList } from './account-list';
import { of } from 'rxjs';
import { DepositDialog } from '../deposit-dialog/deposit-dialog';
import { MatDialog } from '@angular/material/dialog';
import { TransferDialog } from '../transfer-dialog/transfer-dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { OpenAccountDialog } from '../open-account-dialog/open-account-dialog';

describe('AccountList', () => {
  let loadAccounts: () => Promise<AccountResponse[]>;

  const dialogStub = {
    open: vi.fn(),
  };
  const snackBarStub = {
    open: vi.fn(),
  };

  const accounts: AccountResponse[] = [
    {
      id: '0193a1b2-0000-7000-8000-000000000001',
      name: 'Current account',
      iban: 'LU359990000000000001',
      balance: 1234.5,
    },
    {
      id: '0193a1b2-0000-7000-8000-000000000002',
      name: 'Savings account',
      iban: 'LU089990000000000002',
      balance: 0,
    },
  ];

  beforeEach(() => {
    loadAccounts = () => Promise.resolve(accounts);
    dialogStub.open.mockReset().mockReturnValue({ afterClosed: () => of(undefined) });
    snackBarStub.open.mockReset();
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AccountApi,
          useValue: { list: () => resource({ loader: () => loadAccounts() }) },
        },
        { provide: MatDialog, useValue: dialogStub },
        { provide: MatSnackBar, useValue: snackBarStub },
        provideRouter([]),
      ],
    });
  });

  it('should show each account with its name, IBAN and balance', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    const shownAccounts = fixture.nativeElement.querySelectorAll('[data-testid="account"]');
    expect(shownAccounts.length).toBe(2);
    expect(shownAccounts[0].textContent).toContain('Current account');
    expect(shownAccounts[0].textContent).toContain('LU35 9990 0000 0000 0001');
    expect(shownAccounts[0].textContent).toContain('€1,234.50');
    expect(shownAccounts[1].textContent).toContain('Savings account');
    expect(shownAccounts[1].textContent).toContain('LU08 9990 0000 0000 0002');
    expect(shownAccounts[1].textContent).toContain('€0.00');
  });

  it('should link each account name to the page of the account', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    const links = fixture.nativeElement.querySelectorAll('[data-testid="account"] a');
    expect(links.length).toBe(2);
    expect(links[0].textContent.trim()).toBe('Current account');
    expect(links[0].getAttribute('href')).toBe(`/accounts/${accounts[0].id}`);
    expect(links[1].textContent.trim()).toBe('Savings account');
    expect(links[1].getAttribute('href')).toBe(`/accounts/${accounts[1].id}`);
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

  it('should open the deposit dialog when the user clicks the deposit button', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="deposit"]').click();
    await fixture.whenStable();

    expect(dialogStub.open).toHaveBeenCalledWith(
      DepositDialog,
      expect.objectContaining({ data: accounts[0] }),
    );
  });

  it('should show the new balance and confirm the deposit', async () => {
    const updatedAccount: AccountResponse = { ...accounts[0], balance: 1245 };
    dialogStub.open.mockReturnValue({ afterClosed: () => of(updatedAccount) });
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="deposit"]').click();
    await fixture.whenStable();

    const firstAccount = fixture.nativeElement.querySelector('[data-testid="account"]');
    expect(firstAccount.textContent).toContain('€1,245.00');
    expect(snackBarStub.open).toHaveBeenCalledWith('Deposit made.', 'Close');
  });

  it('should not reload the accounts when the dialog closes without a deposit', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    loadAccounts = () => Promise.resolve([{ ...accounts[0], balance: 1245 }, accounts[1]]);
    fixture.nativeElement.querySelector('[data-testid="deposit"]').click();
    await fixture.whenStable();

    const firstAccount = fixture.nativeElement.querySelector('[data-testid="account"]');
    expect(firstAccount.textContent).toContain('€1,234.50');
    expect(snackBarStub.open).not.toHaveBeenCalled();
  });

  it('should open the new transfer dialog when the user clicks the new transfer button', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="new-transfer"]').click();
    await fixture.whenStable();

    expect(dialogStub.open).toHaveBeenCalledWith(
      TransferDialog,
      expect.objectContaining({ data: accounts }),
    );
  });

  it('should show the new balances of both accounts and confirm a transfer between them', async () => {
    const debitedAccount: AccountResponse = { ...accounts[0], balance: 1134.5 };
    const creditedAccount: AccountResponse = { ...accounts[1], balance: 100 };
    dialogStub.open.mockReturnValue({ afterClosed: () => of(debitedAccount) });
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    loadAccounts = () => Promise.resolve([debitedAccount, creditedAccount]);
    fixture.nativeElement.querySelector('[data-testid="new-transfer"]').click();
    await fixture.whenStable();

    const shownAccounts = fixture.nativeElement.querySelectorAll('[data-testid="account"]');
    expect(shownAccounts[0].textContent).toContain('€1,134.50');
    expect(shownAccounts[1].textContent).toContain('€100.00');
    expect(snackBarStub.open).toHaveBeenCalledWith('Transfer sent.', 'Close');
  });

  it('should open the new account dialog when the user clicks the new account button', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="new-account"]').click();
    await fixture.whenStable();

    expect(dialogStub.open).toHaveBeenCalledWith(OpenAccountDialog, expect.anything());
  });

  it('should show the new account at the end of the list and confirm it', async () => {
    const newAccount: AccountResponse = {
      id: '0193a1b2-0000-7000-8000-000000000003',
      name: 'Holidays',
      iban: 'LU629990000000000003',
      balance: 0,
    };
    dialogStub.open.mockReturnValue({ afterClosed: () => of(newAccount) });
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="new-account"]').click();
    await fixture.whenStable();

    const shownAccounts = fixture.nativeElement.querySelectorAll('[data-testid="account"]');
    expect(shownAccounts.length).toBe(3);
    expect(shownAccounts[2].textContent).toContain('Holidays');
    expect(snackBarStub.open).toHaveBeenCalledWith('Account opened.', 'Close');
  });

  it('should not change the list when the dialog closes without a new account', async () => {
    const fixture = TestBed.createComponent(AccountList);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="new-account"]').click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelectorAll('[data-testid="account"]').length).toBe(2);
    expect(snackBarStub.open).not.toHaveBeenCalled();
  });
});
