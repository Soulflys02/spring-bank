import { Clipboard } from '@angular/cdk/clipboard';
import { resource } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AccountResponse } from '../../api';
import { AccountApi } from '../account-api';
import { AccountDetail } from './account-detail';

describe('AccountDetail', () => {
  let loadAccount: (accountId: string) => Promise<AccountResponse>;

  const account: AccountResponse = {
    id: '0193a1b2-0000-7000-8000-000000000001',
    name: 'Current account',
    iban: 'LU359990000000000001',
    balance: 1234.5,
  };

  const snackBarStub = {
    open: vi.fn(),
  };
  const dialogStub = {
    open: vi.fn(),
  };

  beforeEach(() => {
    loadAccount = (accountId) =>
      accountId === account.id ? Promise.resolve(account) : Promise.reject(new Error('Not Found'));
    snackBarStub.open.mockReset();
    dialogStub.open.mockReset();
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AccountApi,
          useValue: {
            get: (accountId: () => string) =>
              resource({ params: accountId, loader: ({ params }) => loadAccount(params) }),
          },
        },
        { provide: MatSnackBar, useValue: snackBarStub },
        { provide: MatDialog, useValue: dialogStub },
        provideRouter([]),
      ],
    });
  });

  function createAccountDetail() {
    const fixture = TestBed.createComponent(AccountDetail);
    fixture.componentRef.setInput('id', account.id);
    return fixture;
  }

  it('should show the name, IBAN and balance of the account', async () => {
    const fixture = createAccountDetail();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Current account');
    expect(fixture.nativeElement.textContent).toContain('LU35 9990 0000 0000 0001');
    expect(fixture.nativeElement.textContent).toContain('€1,234.50');
  });

  it('should mark the account as loading until it arrives', () => {
    loadAccount = () => new Promise(() => {});
    const fixture = createAccountDetail();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('should explain that the account cannot be loaded', async () => {
    loadAccount = () => Promise.reject(new Error('Internal Server Error'));
    const fixture = createAccountDetail();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Your account could not be loaded.');
  });

  it('should load the account again on retry', async () => {
    loadAccount = () => Promise.reject(new Error('Internal Server Error'));
    const fixture = createAccountDetail();
    await fixture.whenStable();

    loadAccount = () => Promise.resolve(account);
    fixture.nativeElement.querySelector('[data-testid="retry"]').click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Current account');
  });

  it('should copy the IBAN and confirm it', async () => {
    const copy = vi.spyOn(TestBed.inject(Clipboard), 'copy').mockReturnValue(true);
    const fixture = createAccountDetail();
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="copy-iban"]').click();

    expect(copy).toHaveBeenCalledWith(account.iban);
    expect(snackBarStub.open).toHaveBeenCalledWith('IBAN copied.', 'Close');
  });

  it('should show the new balance after a deposit', async () => {
    dialogStub.open.mockReturnValue({ afterClosed: () => of({ ...account, balance: 1334.5 }) });
    const fixture = createAccountDetail();
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="deposit"]').click();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('€1,334.50');
  });

  it('should show the new balance after a transfer from this account', async () => {
    dialogStub.open.mockReturnValue({ afterClosed: () => of({ ...account, balance: 1184.5 }) });
    const fixture = createAccountDetail();
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="new-transfer"]').click();
    await fixture.whenStable();

    expect(dialogStub.open.mock.calls[0][1].data).toEqual([account]);
    expect(fixture.nativeElement.textContent).toContain('€1,184.50');
  });

  it('should link back to the accounts, even before the account arrives', () => {
    loadAccount = () => new Promise(() => {});
    const fixture = createAccountDetail();
    fixture.detectChanges();

    const link: HTMLAnchorElement = fixture.nativeElement.querySelector('a[href="/"]');
    expect(link.textContent).toContain('Your accounts');
  });
});
