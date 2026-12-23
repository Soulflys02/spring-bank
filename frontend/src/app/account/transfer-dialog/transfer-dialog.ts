import { Component, computed, inject, signal } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { AccountResponse } from '../../api';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButton } from '@angular/material/button';
import { IbanPipe } from '../iban-pipe';
import { AccountApi } from '../account-api';
import { form, FormRoot, FormField } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { CurrencyPipe } from '@angular/common';
import { compactIban, TransferForm, transferSchema } from './transfer-schema';

@Component({
  imports: [
    MatDialogModule,
    MatInputModule,
    MatSelectModule,
    MatButton,
    IbanPipe,
    FormRoot,
    FormField,
    CurrencyPipe,
  ],
  selector: 'app-transfer-dialog',
  templateUrl: './transfer-dialog.html',
})
export class TransferDialog {
  protected readonly accounts = inject<AccountResponse[]>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<TransferDialog, AccountResponse>);
  private readonly accountApi = inject(AccountApi);
  private readonly transferModel = signal<TransferForm>({
    fromAccountId: this.accounts[0].id,
    toIban: '',
    amount: NaN,
  });
  private readonly idempotencyKey = crypto.randomUUID();
  protected readonly transferForm = form(this.transferModel, transferSchema(this.accounts), {
    submission: {
      action: async (field) => {
        const { fromAccountId, toIban, amount } = field().value();
        // The server may still make the transfer: closing now would hide its result.
        this.dialogRef.disableClose = true;
        try {
          const updatedFromAccount = await firstValueFrom(
            this.accountApi.transfer(
              fromAccountId,
              {
                toIban: compactIban(toIban),
                amount,
              },
              this.idempotencyKey,
            ),
          );
          this.dialogRef.close(updatedFromAccount);
        } catch {
          // The error interceptor already shows it, keep the dialog open so the user can retry.
          this.dialogRef.disableClose = false;
        }
      },
    },
  });
  protected readonly selectedAccount = computed(() =>
    this.accounts.find((account) => account.id === this.transferForm.fromAccountId().value())!,
  );
}
