import { Component, inject, signal } from '@angular/core';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatInputModule } from '@angular/material/input';
import { MatButton } from '@angular/material/button';
import { form, FormRoot, FormField } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { AccountResponse, OpenAccountRequest } from '../../api';
import { AccountApi } from '../account-api';
import { accountNameSchema } from '../account-name-schema';

@Component({
  imports: [MatDialogModule, MatInputModule, MatButton, FormRoot, FormField],
  selector: 'app-open-account-dialog',
  templateUrl: './open-account-dialog.html',
})
export class OpenAccountDialog {
  private readonly accountApi = inject(AccountApi);
  private readonly openAccountModel = signal<OpenAccountRequest>({ name: '' });
  private readonly dialogRef = inject(MatDialogRef<OpenAccountDialog, AccountResponse>);
  protected readonly openAccountForm = form(this.openAccountModel, accountNameSchema, {
    submission: {
      action: async (field) => {
        const name = field().value().name.trim();
        // The server may still open the account: closing now would hide its result.
        this.dialogRef.disableClose = true;
        try {
          const openedAccount = await firstValueFrom(this.accountApi.openAccount({ name }));
          this.dialogRef.close(openedAccount);
        } catch {
          // The error interceptor already shows it, keep the dialog open so the user can retry.
          this.dialogRef.disableClose = false;
        }
      },
    },
  });
}
