import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { MatDialogHarness, MatTestDialogOpener } from '@angular/material/dialog/testing';
import { MatFormFieldHarness } from '@angular/material/form-field/testing';
import { MatInputHarness } from '@angular/material/input/testing';
import { AccountResponse } from '../../api';
import { DepositDialog } from './deposit-dialog';
import { AccountApi } from '../account-api';
import { NEVER, of, throwError } from 'rxjs';

describe('DepositDialog', () => {
  const account: AccountResponse = {
    id: '0193a1b2-0000-7000-8000-000000000001',
    iban: 'LU359990000000000001',
    balance: 1234.5,
  };
  const updatedAccount: AccountResponse = { ...account, balance: 1335 };
  const accountApiStub = {
    deposit: vi.fn(),
  };

  beforeEach(() => {
    accountApiStub.deposit.mockReset().mockReturnValue(of(updatedAccount));
    TestBed.configureTestingModule({
      providers: [
        { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
        { provide: AccountApi, useValue: accountApiStub },
      ],
    });
  });

  async function openDialog() {
    const fixture = TestBed.createComponent(
      MatTestDialogOpener.withComponent(DepositDialog, { data: account }),
    );
    await fixture.whenStable();
    const loader = TestbedHarnessEnvironment.documentRootLoader(fixture);
    return { fixture, loader };
  }

  it('says what it does in its title', async () => {
    const { loader } = await openDialog();
    const dialog = await loader.getHarness(MatDialogHarness);

    expect(await dialog.getTitleText()).toBe('Deposit money');
  });

  it('summarizes the account', async () => {
    const { loader } = await openDialog();
    const dialog = await loader.getHarness(MatDialogHarness);

    const content = await dialog.getContentText();
    expect(content).toContain('LU35 9990 0000 0000 0001');
    expect(content).toContain('€1,234.50');
  });

  it('asks for an amount in euros', async () => {
    const { loader } = await openDialog();
    const amountField = await loader.getHarness(
      MatFormFieldHarness.with({ floatingLabelText: 'Amount' }),
    );
    const amountInput = await loader.getHarness(MatInputHarness);

    expect(await amountField.getPrefixText()).toBe('€');
    expect(await amountField.getTextHints()).toEqual(['In euros, at most two decimals.']);
    expect(await amountInput.getType()).toBe('number');
  });

  it('closes without a result on cancel', async () => {
    const { fixture, loader } = await openDialog();
    const dialog = await loader.getHarness(MatDialogHarness);

    const cancel = await dialog.getHarness(MatButtonHarness.with({ text: 'Cancel' }));
    await cancel.click();
    await fixture.whenStable();

    expect(await loader.hasHarness(MatDialogHarness)).toBe(false);
    expect(fixture.componentInstance.closedResult).toBeFalsy();
  });

  it('sends the deposit and closes with the updated account on submit', async () => {
    const { fixture, loader } = await openDialog();
    const dialog = await loader.getHarness(MatDialogHarness);
    const amountInput = await loader.getHarness(MatInputHarness);
    const submit = await dialog.getHarness(MatButtonHarness.with({ text: 'Deposit' }));

    await amountInput.setValue('100.5');
    await submit.click();
    await fixture.whenStable();

    expect(accountApiStub.deposit).toHaveBeenCalledWith(account.id, { amount: 100.5 });
    expect(fixture.componentInstance.closedResult).toEqual(updatedAccount);
  });

  it('does not send an invalid amount and explains why', async () => {
    const { fixture, loader } = await openDialog();
    const dialog = await loader.getHarness(MatDialogHarness);
    const amountInput = await loader.getHarness(MatInputHarness);
    const submit = await dialog.getHarness(MatButtonHarness.with({ text: 'Deposit' }));

    await amountInput.setValue('10.555');
    await submit.click();
    await fixture.whenStable();

    const amountField = await loader.getHarness(MatFormFieldHarness);
    expect(accountApiStub.deposit).not.toHaveBeenCalled();
    expect(await amountField.getTextErrors()).toEqual([
      'Enter an amount above 0 with at most two decimals.',
    ]);
  });

  it('stays open when the deposit fails and lets the user retry', async () => {
    accountApiStub.deposit.mockReturnValueOnce(
      throwError(() => new Error('Internal Server Error')),
    );
    const { fixture, loader } = await openDialog();
    const dialog = await loader.getHarness(MatDialogHarness);
    const amountInput = await loader.getHarness(MatInputHarness);
    const submit = await dialog.getHarness(MatButtonHarness.with({ text: 'Deposit' }));

    await amountInput.setValue('100.5');
    await submit.click();
    await fixture.whenStable();

    expect(await loader.hasHarness(MatDialogHarness)).toBe(true);

    await submit.click();
    await fixture.whenStable();

    expect(accountApiStub.deposit).toHaveBeenCalledTimes(2);
    expect(fixture.componentInstance.closedResult).toEqual(updatedAccount);
  });

  it('disables Deposit while the deposit is being sent', async () => {
    accountApiStub.deposit.mockReturnValueOnce(NEVER);
    const { loader } = await openDialog();
    const dialog = await loader.getHarness(MatDialogHarness);
    const amountInput = await loader.getHarness(MatInputHarness);
    const submit = await dialog.getHarness(MatButtonHarness.with({ text: 'Deposit' }));

    await amountInput.setValue('100.5');
    await submit.click();

    expect(await submit.isDisabled()).toBe(true);
  });
});
