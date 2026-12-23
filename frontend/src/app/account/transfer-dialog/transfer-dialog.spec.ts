import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TransferDialog } from './transfer-dialog';
import { AccountApi } from '../account-api';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { MatDialogHarness, MatTestDialogOpener } from '@angular/material/dialog/testing';
import { of, Subject, throwError } from 'rxjs';
import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { AccountResponse } from '../../api';
import { MatSelectHarness } from '@angular/material/select/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MatInputHarness } from '@angular/material/input/testing';
import { MatFormFieldHarness } from '@angular/material/form-field/testing';

describe('TransferDialog', () => {
  let fixture: ComponentFixture<MatTestDialogOpener<TransferDialog, AccountResponse>>;
  let loader: HarnessLoader;
  let from: MatSelectHarness;
  let to: MatInputHarness;
  let amount: MatInputHarness;
  let submitButton: MatButtonHarness;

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
      balance: 1000.0,
    },
  ];
  const updatedAccount = { ...accounts[1], balance: 900 };
  const accountApiStub = {
    transfer: vi.fn(),
  };

  beforeEach(async () => {
    accountApiStub.transfer.mockReset().mockReturnValue(of(updatedAccount));
    TestBed.configureTestingModule({
      providers: [
        { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
        { provide: AccountApi, useValue: accountApiStub },
      ],
    });

    fixture = TestBed.createComponent(
      MatTestDialogOpener.withComponent<TransferDialog, AccountResponse>(TransferDialog, {
        data: accounts,
      }),
    );
    loader = TestbedHarnessEnvironment.documentRootLoader(fixture);
    await fixture.whenStable();

    const dialog = await loader.getHarness(MatDialogHarness);
    from = await loader.getHarness(MatSelectHarness);
    to = await loader.getHarness(
      MatInputHarness.with({ selector: '[data-testid="beneficiary-iban"]' }),
    );
    amount = await loader.getHarness(MatInputHarness.with({ selector: '[data-testid="amount"]' }));
    submitButton = await dialog.getHarness(MatButtonHarness.with({ text: 'Transfer' }));
  });

  it('sends the transfer from the chosen account and closes with the updated account', async () => {
    await from.clickOptions({ text: /LU08 9990 0000 0000 0002/ });
    await to.setValue('lu35 9990 0000 0000 0001');
    await amount.setValue('100');
    await submitButton.click();
    await fixture.whenStable();

    expect(accountApiStub.transfer).toHaveBeenCalledWith(
      accounts[1].id,
      { toIban: accounts[0].iban, amount: 100 },
      expect.any(String),
    );
    expect(fixture.componentInstance.closedResult).toEqual(updatedAccount);
  });

  it('stays open when the transfer fails and lets the user retry with the same idempotency key', async () => {
    accountApiStub.transfer.mockReturnValueOnce(
      throwError(() => new Error('Internal Server Error')),
    );

    await from.clickOptions({ text: /LU08 9990 0000 0000 0002/ });
    await to.setValue('LU35 9990 0000 0000 0001');
    await amount.setValue('100');
    await submitButton.click();
    await fixture.whenStable();

    expect(await loader.hasHarness(MatDialogHarness)).toBe(true);

    await submitButton.click();
    await fixture.whenStable();

    expect(accountApiStub.transfer).toHaveBeenCalledTimes(2);
    const [firstTry, retry] = accountApiStub.transfer.mock.calls;
    expect(retry).toEqual(firstTry);
    expect(fixture.componentInstance.closedResult).toEqual(updatedAccount);
  });

  it('does not send an invalid transfer and explains why', async () => {
    await to.setValue('LU08 9990 0000 0000 0002');
    await amount.setValue('2000');
    await submitButton.click();
    await fixture.whenStable();

    expect(accountApiStub.transfer).not.toHaveBeenCalled();
    const amountField = await loader.getHarness(
      MatFormFieldHarness.with({ floatingLabelText: 'Amount' }),
    );
    expect(await amountField.getTextErrors()).toEqual([
      'The amount exceeds the balance of this account.',
    ]);
  });

  it('shows the name and IBAN of each account in the list', async () => {
    await from.open();
    const options = await from.getOptions();

    expect(await options[0].getText()).toContain('Current account');
    expect(await options[0].getText()).toContain('LU35 9990 0000 0000 0001');
    expect(await options[1].getText()).toContain('Savings account');
    expect(await options[1].getText()).toContain('LU08 9990 0000 0000 0002');
  });

  it('shows the chosen account name in the field and its IBAN and balance below', async () => {
    await from.clickOptions({ text: /Savings account/ });
    const fromField = await loader.getHarness(
      MatFormFieldHarness.with({ floatingLabelText: 'From' }),
    );

    expect(await from.getValueText()).toBe('Savings account');
    const [hint] = await fromField.getTextHints();
    expect(hint).toContain('LU08 9990 0000 0000 0002');
    expect(hint).toContain('Balance: €1,000.00');
  });

  it('cannot be closed while the transfer is being sent, but can be after a failure', async () => {
    const response = new Subject<AccountResponse>();
    accountApiStub.transfer.mockReturnValueOnce(response);
    const dialog = await loader.getHarness(MatDialogHarness);
    const cancel = await dialog.getHarness(MatButtonHarness.with({ text: 'Cancel' }));

    await from.clickOptions({ text: /LU08 9990 0000 0000 0002/ });
    await to.setValue('LU35 9990 0000 0000 0001');
    await amount.setValue('100');
    await submitButton.click();
    await dialog.close();

    expect(await cancel.isDisabled()).toBe(true);
    expect(await loader.hasHarness(MatDialogHarness)).toBe(true);

    response.error(new Error('Internal Server Error'));
    await fixture.whenStable();

    expect(await cancel.isDisabled()).toBe(false);
    await dialog.close();
    expect(await loader.hasHarness(MatDialogHarness)).toBe(false);
  });
});
