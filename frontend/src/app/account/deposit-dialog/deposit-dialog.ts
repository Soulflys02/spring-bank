import { Component, inject, signal } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { AccountResponse, DepositRequest } from '../../api';
import { CurrencyPipe } from '@angular/common';
import { MatInputModule } from '@angular/material/input';
import { MatButton } from '@angular/material/button';
import { IbanPipe } from '../iban-pipe';
import { AccountApi } from '../account-api';
import { form, FormRoot, FormField } from '@angular/forms/signals';
import { depositSchema } from './deposit-schema';
import { firstValueFrom } from 'rxjs';

@Component({
  imports: [
    MatDialogModule,
    CurrencyPipe,
    MatInputModule,
    MatButton,
    IbanPipe,
    FormRoot,
    FormField,
  ],
  selector: 'app-deposit-dialog',
  templateUrl: './deposit-dialog.html',
})
export class DepositDialog {
  protected readonly account = inject<AccountResponse>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<DepositDialog, AccountResponse>);
  private readonly accountApi = inject(AccountApi);
  private readonly depositModel = signal<DepositRequest>({ amount: NaN });
  private readonly idempotencyKey = crypto.randomUUID();
  protected readonly depositForm = form(this.depositModel, depositSchema, {
    submission: {
      action: async (field) => {
        // The server may still make the deposit: closing now would hide its result.
        this.dialogRef.disableClose = true;
        try {
          const updatedAccount = await firstValueFrom(
            this.accountApi.deposit(this.account.id, field().value(), this.idempotencyKey),
          );
          this.dialogRef.close(updatedAccount);
        } catch {
          // The error interceptor already shows it, keep the dialog open so the user can retry.
          this.dialogRef.disableClose = false;
        }
      },
    },
  });
}
