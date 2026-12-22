import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { MatDateRangeInputHarness } from '@angular/material/datepicker/testing';
import { MatDialogHarness, MatTestDialogOpener } from '@angular/material/dialog/testing';
import { MatFormFieldHarness } from '@angular/material/form-field/testing';
import { of, throwError } from 'rxjs';
import { AccountApi } from '../account-api';
import { ExportEntriesDialog } from './export-entries-dialog';

describe('ExportEntriesDialog', () => {
  let fixture: ComponentFixture<MatTestDialogOpener<ExportEntriesDialog>>;
  let loader: HarnessLoader;
  let period: MatDateRangeInputHarness;
  let exportButton: MatButtonHarness;
  let downloads: { name: string; url: string }[];

  const accountId = '0193a1b2-0000-7000-8000-000000000001';
  const file = new Blob(['Date;Type;Counterparty IBAN;Amount;Balance\r\n']);
  const accountApiStub = {
    exportEntries: vi.fn(),
  };

  beforeEach(async () => {
    accountApiStub.exportEntries.mockReset().mockReturnValue(of(file));
    // The test environment cannot download: record what the browser would save.
    downloads = [];
    URL.createObjectURL = vi.fn(() => 'blob:entries');
    URL.revokeObjectURL = vi.fn();
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (
      this: HTMLAnchorElement,
    ) {
      downloads.push({ name: this.download, url: this.href });
    });
    TestBed.configureTestingModule({
      providers: [
        { provide: AccountApi, useValue: accountApiStub },
        { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
      ],
    });

    fixture = TestBed.createComponent(
      MatTestDialogOpener.withComponent(ExportEntriesDialog, { data: accountId }),
    );
    loader = TestbedHarnessEnvironment.documentRootLoader(fixture);
    period = await loader.getHarness(MatDateRangeInputHarness);
    exportButton = await loader.getHarness(MatButtonHarness.with({ text: 'Export' }));
  });

  afterEach(() => vi.restoreAllMocks());

  it('downloads the entries of the period, typed day first, and closes', async () => {
    await (await period.getStartInput()).setValue('10/12/2026');
    await (await period.getEndInput()).setValue('22/12/2026');

    await exportButton.click();

    expect(accountApiStub.exportEntries).toHaveBeenCalledExactlyOnceWith(accountId, {
      from: '2026-12-10',
      to: '2026-12-22',
    });
    expect(URL.createObjectURL).toHaveBeenCalledWith(file);
    expect(downloads).toEqual([{ name: 'entries.csv', url: 'blob:entries' }]);
    expect(await loader.hasHarness(MatDialogHarness)).toBe(false);
  });

  it('downloads nothing and stays open when the export fails', async () => {
    accountApiStub.exportEntries.mockReturnValue(throwError(() => new Error('Server error')));
    await (await period.getStartInput()).setValue('10/12/2026');
    await (await period.getEndInput()).setValue('22/12/2026');

    await exportButton.click();

    expect(accountApiStub.exportEntries).toHaveBeenCalledOnce();
    expect(downloads).toEqual([]);
    expect(await loader.hasHarness(MatDialogHarness)).toBe(true);
  });

  it.each([
    { missing: 'start', start: '', end: '22/12/2026' },
    { missing: 'end', start: '10/12/2026', end: '' },
  ])('asks for both dates when the $missing date is missing', async ({ start, end }) => {
    await (await period.getStartInput()).setValue(start);
    await (await period.getEndInput()).setValue(end);

    await exportButton.click();

    const field = await loader.getHarness(MatFormFieldHarness);
    expect(await field.getTextErrors()).toEqual([
      'Enter a start date and an end date (DD/MM/YYYY).',
    ]);
    expect(accountApiStub.exportEntries).not.toHaveBeenCalled();
  });

  it('refuses a period that ends before it starts', async () => {
    await (await period.getStartInput()).setValue('22/12/2026');
    await (await period.getEndInput()).setValue('10/12/2026');

    await exportButton.click();

    const field = await loader.getHarness(MatFormFieldHarness);
    expect(await field.getTextErrors()).toEqual([
      'The end date must not be before the start date.',
    ]);
    expect(accountApiStub.exportEntries).not.toHaveBeenCalled();
  });
});
