import { HarnessLoader } from '@angular/cdk/testing';
import { TestbedHarnessEnvironment } from '@angular/cdk/testing/testbed';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatButtonHarness } from '@angular/material/button/testing';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { MatDialogHarness, MatTestDialogOpener } from '@angular/material/dialog/testing';
import { of, throwError } from 'rxjs';
import { CustomerApi } from '../customer-api';
import { CloseCustomerDialog } from './close-customer-dialog';

describe('CloseCustomerDialog', () => {
  let fixture: ComponentFixture<MatTestDialogOpener<CloseCustomerDialog, boolean>>;
  let loader: HarnessLoader;

  const customerApiStub = {
    close: vi.fn(),
  };

  beforeEach(async () => {
    customerApiStub.close.mockReset().mockReturnValue(of(null));
    TestBed.configureTestingModule({
      providers: [
        { provide: CustomerApi, useValue: customerApiStub },
        { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
      ],
    });

    fixture = TestBed.createComponent(
      MatTestDialogOpener.withComponent<CloseCustomerDialog, boolean>(CloseCustomerDialog),
    );
    loader = TestbedHarnessEnvironment.documentRootLoader(fixture);
    await fixture.whenStable();
  });

  it('closes the customer account and closes with true', async () => {
    const confirmButton = await loader.getHarness(
      MatButtonHarness.with({ text: 'Close my customer account' }),
    );

    await confirmButton.click();
    await fixture.whenStable();

    expect(customerApiStub.close).toHaveBeenCalled();
    expect(fixture.componentInstance.closedResult).toBe(true);
  });

  it('stays open when the closure fails and lets the user retry', async () => {
    customerApiStub.close.mockReturnValueOnce(throwError(() => new Error('Service Unavailable')));
    const confirmButton = await loader.getHarness(
      MatButtonHarness.with({ text: 'Close my customer account' }),
    );

    await confirmButton.click();
    await fixture.whenStable();

    expect(await loader.hasHarness(MatDialogHarness)).toBe(true);

    await confirmButton.click();
    await fixture.whenStable();

    expect(fixture.componentInstance.closedResult).toBe(true);
  });
});
