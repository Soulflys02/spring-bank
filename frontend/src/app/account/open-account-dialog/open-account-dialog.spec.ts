import { ComponentFixture, TestBed } from '@angular/core/testing';
import { OpenAccountDialog } from './open-account-dialog';
import { of } from 'rxjs';
import { AccountApi } from '../account-api';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { MatDialogHarness, MatTestDialogOpener } from '@angular/material/dialog/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { HarnessLoader } from '@angular/cdk/testing';
import { MatInputHarness } from '@angular/material/input/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { AccountResponse } from '../../api';
import { MatFormFieldHarness } from '@angular/material/form-field/testing';

describe('OpenAccountDialog', () => {
  let fixture: ComponentFixture<MatTestDialogOpener<OpenAccountDialog, AccountResponse>>;
  let loader: HarnessLoader;

  const accountApiStub = {
    openAccount: vi.fn(),
  };

  const openedAccount: AccountResponse = {
    id: '0193a1b2-0000-7000-8000-000000000001',
    name: 'Savings account',
    iban: 'LU359990000000000001',
    balance: 0,
  };

  beforeEach(async () => {
    accountApiStub.openAccount.mockReset().mockReturnValue(of(openedAccount));
    TestBed.configureTestingModule({
      providers: [
        { provide: AccountApi, useValue: accountApiStub },
        { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
      ],
    });

    fixture = TestBed.createComponent(
      MatTestDialogOpener.withComponent<OpenAccountDialog, AccountResponse>(OpenAccountDialog),
    );
    loader = TestbedHarnessEnvironment.documentRootLoader(fixture);
    await fixture.whenStable();
  });

  it('opens the account with the trimmed name and closes with it', async () => {
    const nameInput = await loader.getHarness(MatInputHarness);
    const submitButton = await loader.getHarness(MatButtonHarness.with({ text: 'Open account' }));

    await nameInput.setValue('  Savings account  ');
    await submitButton.click();
    await fixture.whenStable();

    expect(accountApiStub.openAccount).toHaveBeenCalledWith({ name: 'Savings account' });
    expect(fixture.componentInstance.closedResult).toEqual(openedAccount);
  });

  it('closes without a result on cancel', async () => {
    const cancelButton = await loader.getHarness(MatButtonHarness.with({ text: 'Cancel' }));
    await cancelButton.click();
    await fixture.whenStable();

    expect(accountApiStub.openAccount).not.toHaveBeenCalled();
    expect(await loader.hasHarness(MatDialogHarness)).toBe(false);
    expect(fixture.componentInstance.closedResult).toBeFalsy();
  });

  it('does not open an account with an invalid name and explains why', async () => {
    const submitButton = await loader.getHarness(MatButtonHarness.with({ text: 'Open account' }));

    await submitButton.click();
    await fixture.whenStable();

    expect(accountApiStub.openAccount).not.toHaveBeenCalled();
    const nameField = await loader.getHarness(
      MatFormFieldHarness.with({ floatingLabelText: 'Account name' }),
    );
    expect(await nameField.getTextErrors()).toEqual(['Enter a name.']);
  });
});
