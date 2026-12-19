import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { MatDialogHarness, MatTestDialogOpener } from '@angular/material/dialog/testing';
import { of, throwError } from 'rxjs';
import { AccountResponse } from '../../api';
import { AccountApi } from '../account-api';
import { CloseAccountDialog } from './close-account-dialog';

describe('CloseAccountDialog', () => {
  let fixture: ComponentFixture<MatTestDialogOpener<CloseAccountDialog, boolean>>;
  let loader: HarnessLoader;

  const account: AccountResponse = {
    id: '0193a1b2-0000-7000-8000-000000000001',
    name: 'Savings account',
    iban: 'LU359990000000000001',
    balance: 0,
  };
  const accountApiStub = {
    closeAccount: vi.fn(),
  };

  beforeEach(async () => {
    accountApiStub.closeAccount.mockReset().mockReturnValue(of(null));
    TestBed.configureTestingModule({
      providers: [
        { provide: AccountApi, useValue: accountApiStub },
        { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
      ],
    });

    fixture = TestBed.createComponent(
      MatTestDialogOpener.withComponent<CloseAccountDialog, boolean>(CloseAccountDialog, {
        data: account,
      }),
    );
    loader = TestbedHarnessEnvironment.documentRootLoader(fixture);
    await fixture.whenStable();
  });

  it('closes the account and closes with true', async () => {
    const confirmButton = await loader.getHarness(MatButtonHarness.with({ text: 'Close account' }));

    await confirmButton.click();
    await fixture.whenStable();

    expect(accountApiStub.closeAccount).toHaveBeenCalledWith(account.id);
    expect(fixture.componentInstance.closedResult).toBe(true);
  });

  it('stays open when the closure is refused and lets the user retry', async () => {
    accountApiStub.closeAccount.mockReturnValueOnce(throwError(() => new Error('Conflict')));
    const confirmButton = await loader.getHarness(MatButtonHarness.with({ text: 'Close account' }));

    await confirmButton.click();
    await fixture.whenStable();

    expect(await loader.hasHarness(MatDialogHarness)).toBe(true);

    await confirmButton.click();
    await fixture.whenStable();

    expect(fixture.componentInstance.closedResult).toBe(true);
  });
});
