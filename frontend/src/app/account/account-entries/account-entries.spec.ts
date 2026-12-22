import { manualChangeDetection } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { resource } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatDialog } from '@angular/material/dialog';
import { MatPaginatorHarness } from '@angular/material/paginator/testing';
import { PagedModelEntryResponse } from '../../api';
import { AccountApi } from '../account-api';
import { ExportEntriesDialog } from '../export-entries-dialog/export-entries-dialog';
import { AccountEntries } from './account-entries';

describe('AccountEntries', () => {
  let fixture: ComponentFixture<AccountEntries>;
  let loadEntries: (params: {
    accountId: string;
    page: number;
    size: number;
  }) => Promise<PagedModelEntryResponse>;

  const accountId = '0193a1b2-0000-7000-8000-000000000001';
  const dialogStub = { open: vi.fn() };

  // Midday UTC, so the date is the same in any time zone the tests run in.
  const firstPage: PagedModelEntryResponse = {
    content: [
      { id: '1', type: 'DEPOSIT', amount: 100, createdAt: '2026-12-09T12:00:00Z' },
      {
        id: '2',
        type: 'TRANSFER',
        amount: -50,
        counterpartyIban: 'LU489990000000000002',
        createdAt: '2026-12-08T12:00:00Z',
      },
      {
        id: '3',
        type: 'TRANSFER',
        amount: 250,
        counterpartyIban: 'LU129990000000000007',
        createdAt: '2026-12-07T12:00:00Z',
      },
    ],
    // The start of a longer history, for the paginator.
    page: { number: 0, size: 10, totalElements: 23, totalPages: 3 },
  };

  beforeEach(() => {
    dialogStub.open.mockReset();
    loadEntries = vi.fn(() => Promise.resolve(firstPage));
    TestBed.configureTestingModule({
      providers: [
        { provide: MatDialog, useValue: dialogStub },
        {
          provide: AccountApi,
          useValue: {
            getEntries: (id: () => string, page: () => number, size: () => number) =>
              resource({
                params: () => ({ accountId: id(), page: page(), size: size() }),
                loader: ({ params }) => loadEntries(params),
              }),
          },
        },
      ],
    });
    fixture = TestBed.createComponent(AccountEntries);
    fixture.componentRef.setInput('accountId', accountId);
  });

  it('should show the first page of operations with their date, label and amount', async () => {
    await fixture.whenStable();

    expect(loadEntries).toHaveBeenCalledWith(expect.objectContaining({ accountId }));
    const rows = fixture.nativeElement.querySelectorAll('[data-testid="entry"]');
    expect(rows.length).toBe(3);
    expect(rows[0].textContent).toContain('Dec 9, 2026');
    expect(rows[0].textContent).toContain('Deposit');
    expect(rows[0].textContent).toContain('+€100.00');
    expect(rows[0].querySelector('.text-success')).not.toBeNull();
    expect(rows[1].textContent).toContain('Transfer sent');
    expect(rows[1].textContent).toContain('To LU48 9990 0000 0000 0002');
    expect(rows[1].textContent).toContain('-€50.00');
    expect(rows[1].querySelector('.text-success')).toBeNull();
    expect(rows[2].textContent).toContain('Transfer received');
    expect(rows[2].textContent).toContain('From LU12 9990 0000 0000 0007');
    expect(rows[2].textContent).toContain('+€250.00');
  });

  it('should show a page of placeholder rows, and no paginator, until the operations arrive', () => {
    loadEntries = () => new Promise(() => {});
    fixture.detectChanges();

    expect(fixture.nativeElement.getAttribute('aria-busy')).toBe('true');
    const rows = fixture.nativeElement.querySelectorAll('[data-testid="entry"]');
    expect(rows.length).toBe(10);
    expect(rows[0].querySelector('app-skeleton')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('mat-paginator')).toBeNull();
  });

  it('should say when the account has no operation yet', async () => {
    loadEntries = () =>
      Promise.resolve({
        content: [],
        page: { number: 0, size: 10, totalElements: 0, totalPages: 0 },
      });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('No operations yet.');
    expect(fixture.nativeElement.querySelector('table')).toBeNull();
  });

  it('should explain that the operations cannot be loaded', async () => {
    loadEntries = () => Promise.reject(new Error('Internal Server Error'));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain(
      "Your account's operations could not be loaded.",
    );
  });

  it('should load the operations again on retry', async () => {
    loadEntries = () => Promise.reject(new Error('Internal Server Error'));
    await fixture.whenStable();

    loadEntries = () => Promise.resolve(firstPage);
    fixture.nativeElement.querySelector('[data-testid="retry"]').click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelectorAll('[data-testid="entry"]').length).toBe(3);
  });

  it('should show where the page is in the history', async () => {
    await fixture.whenStable();
    const paginator =
      await TestbedHarnessEnvironment.loader(fixture).getHarness(MatPaginatorHarness);

    expect(await paginator.getRangeLabel()).toBe('1 – 10 of 23');
  });

  it('should load the next page', async () => {
    await fixture.whenStable();
    const paginator =
      await TestbedHarnessEnvironment.loader(fixture).getHarness(MatPaginatorHarness);

    await paginator.goToNextPage();

    expect(loadEntries).toHaveBeenCalledWith(expect.objectContaining({ page: 1 }));
  });

  it('should keep the total while the next page loads', async () => {
    await fixture.whenStable();
    const paginator =
      await TestbedHarnessEnvironment.loader(fixture).getHarness(MatPaginatorHarness);
    loadEntries = () => new Promise(() => {});

    // The harness waits for a stable app, which a page still loading never is.
    await manualChangeDetection(async () => {
      await paginator.goToNextPage();
      fixture.detectChanges();

      expect(await paginator.getRangeLabel()).toBe('11 – 20 of 23');
    });
  });

  it('should load the chosen number of operations per page', async () => {
    await fixture.whenStable();
    const paginator =
      await TestbedHarnessEnvironment.loader(fixture).getHarness(MatPaginatorHarness);

    await paginator.setPageSize(20);

    expect(loadEntries).toHaveBeenCalledWith(expect.objectContaining({ size: 20 }));
  });

  it('should open the export dialog for this account', async () => {
    const exportButton = await TestbedHarnessEnvironment.loader(fixture).getHarness(
      MatButtonHarness.with({ text: /Export/ }),
    );

    await exportButton.click();

    expect(dialogStub.open).toHaveBeenCalledExactlyOnceWith(ExportEntriesDialog, {
      data: accountId,
    });
  });
});
