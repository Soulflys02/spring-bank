import { Clipboard } from '@angular/cdk/clipboard';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { resource } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatDialog } from '@angular/material/dialog';
import { MatInputHarness } from '@angular/material/input/testing';
import { MatMenuHarness } from '@angular/material/menu/testing';
import { MatSnackBar } from '@angular/material/snack-bar';
import { provideRouter, Router } from '@angular/router';
import { Observable, of } from 'rxjs';
import { AccountResponse, PagedModelEntryResponse, RenameAccountRequest } from '../../api';
import { AccountApi } from '../account-api';
import { AccountDetail } from './account-detail';

describe('AccountDetail', () => {
  let fixture: ComponentFixture<AccountDetail>;
  let loadAccount: (accountId: string) => Promise<AccountResponse>;
  let statusCode: number | undefined;
  let loadEntries: () => Promise<PagedModelEntryResponse>;
  let renameAccount: (accountId: string, body: RenameAccountRequest) => Observable<AccountResponse>;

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
    statusCode = undefined;
    loadEntries = vi.fn(() =>
      Promise.resolve({
        content: [],
        page: { number: 0, size: 10, totalElements: 0, totalPages: 0 },
      }),
    );
    renameAccount = vi.fn(() => of({ ...account, name: 'Holidays' }));
    snackBarStub.open.mockReset();
    dialogStub.open.mockReset();
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AccountApi,
          useValue: {
            get: (accountId: () => string) =>
              Object.assign(
                resource({ params: accountId, loader: ({ params }) => loadAccount(params) }),
                { statusCode: () => statusCode },
              ),
            getEntries: (id: () => string) =>
              resource({ params: () => ({ accountId: id() }), loader: () => loadEntries() }),
            renameAccount,
          },
        },
        { provide: MatSnackBar, useValue: snackBarStub },
        { provide: MatDialog, useValue: dialogStub },
        provideRouter([]),
      ],
    });
    // Nothing loads before the first change detection: a test can still replace loadAccount.
    fixture = TestBed.createComponent(AccountDetail);
    fixture.componentRef.setInput('id', account.id);
  });

  it('should show the name, IBAN and balance of the account', async () => {
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Current account');
    expect(fixture.nativeElement.textContent).toContain('LU35 9990 0000 0000 0001');
    expect(fixture.nativeElement.textContent).toContain('€1,234.50');
  });

  it('should mark the account as loading until it arrives', () => {
    loadAccount = () => new Promise(() => {});
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[aria-busy="true"]')).not.toBeNull();
  });

  it('should explain that the account cannot be loaded', async () => {
    loadAccount = () => Promise.reject(new Error('Internal Server Error'));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Your account could not be loaded.');
  });

  it('should say that the account does not exist', async () => {
    loadAccount = () => Promise.reject(new Error('Not Found'));
    statusCode = 404;
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Account not found.');
  });

  it('should load the account again on retry', async () => {
    loadAccount = () => Promise.reject(new Error('Internal Server Error'));
    await fixture.whenStable();

    loadAccount = () => Promise.resolve(account);
    fixture.nativeElement.querySelector('[data-testid="retry"]').click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Current account');
  });

  it('should copy the IBAN and confirm it', async () => {
    const copy = vi.spyOn(TestBed.inject(Clipboard), 'copy').mockReturnValue(true);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="copy-iban"]').click();

    expect(copy).toHaveBeenCalledWith(account.iban);
    expect(snackBarStub.open).toHaveBeenCalledWith('IBAN copied.', 'Close');
  });

  it('should show the new balance and load the operations again after a deposit', async () => {
    dialogStub.open.mockReturnValue({ afterClosed: () => of({ ...account, balance: 1334.5 }) });
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="deposit"]').click();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('€1,334.50');
    expect(loadEntries).toHaveBeenCalledTimes(2);
  });

  it('should show the new balance and load the operations again after a transfer', async () => {
    dialogStub.open.mockReturnValue({ afterClosed: () => of({ ...account, balance: 1184.5 }) });
    await fixture.whenStable();

    fixture.nativeElement.querySelector('[data-testid="new-transfer"]').click();
    await fixture.whenStable();

    expect(dialogStub.open.mock.calls[0][1].data).toEqual([account]);
    expect(fixture.nativeElement.textContent).toContain('€1,184.50');
    expect(loadEntries).toHaveBeenCalledTimes(2);
  });

  it('should rename the account from its page', async () => {
    await fixture.whenStable();
    const loader = TestbedHarnessEnvironment.loader(fixture);

    await (await loader.getHarness(MatMenuHarness)).clickItem({ text: 'Rename' });
    const nameInput = await loader.getHarness(MatInputHarness);
    expect(await nameInput.getValue()).toBe('Current account');
    await nameInput.setValue('Holidays');
    await (await loader.getHarness(MatButtonHarness.with({ text: 'Save' }))).click();
    await fixture.whenStable();

    expect(renameAccount).toHaveBeenCalledWith(account.id, { name: 'Holidays' });
    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Holidays');
    expect(loadEntries).toHaveBeenCalledTimes(1);
  });

  it('should go back to the accounts and confirm it once the account is closed', async () => {
    loadAccount = () => Promise.resolve({ ...account, balance: 0 });
    dialogStub.open.mockReturnValue({ afterClosed: () => of(true) });
    const navigateByUrl = vi.spyOn(TestBed.inject(Router), 'navigateByUrl');
    await fixture.whenStable();
    const loader = TestbedHarnessEnvironment.loader(fixture);

    await (await loader.getHarness(MatMenuHarness)).clickItem({ text: 'Close account' });

    expect(snackBarStub.open).toHaveBeenCalledWith('Account closed.', 'Close');
    expect(navigateByUrl).toHaveBeenCalledWith('/');
  });

  it('should link back to the accounts, even before the account arrives', () => {
    loadAccount = () => new Promise(() => {});
    fixture.detectChanges();

    const link: HTMLAnchorElement = fixture.nativeElement.querySelector('a[href="/"]');
    expect(link.textContent).toContain('Your accounts');
  });
});
