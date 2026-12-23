import { Component, inject, signal } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { AccountResponse } from '../../api';
import { AccountApi } from '../account-api';
import { MatButtonModule } from '@angular/material/button';
import { firstValueFrom } from 'rxjs';

@Component({
  imports: [MatDialogModule, MatButtonModule],
  selector: 'app-close-account-dialog',
  styleUrl: './close-account-dialog.scss',
  templateUrl: './close-account-dialog.html',
})
export class CloseAccountDialog {
  protected readonly account = inject<AccountResponse>(MAT_DIALOG_DATA);
  protected readonly isClosing = signal(false);
  private readonly dialogRef = inject(MatDialogRef<CloseAccountDialog, boolean>);
  private readonly accountApi = inject(AccountApi);

  protected async closeAccount(): Promise<void> {
    // The server may still make the closure: closing the dialog now would hide its result.
    this.dialogRef.disableClose = true;
    this.isClosing.set(true);
    try {
      await firstValueFrom(this.accountApi.closeAccount(this.account.id));
      this.dialogRef.close(true);
    } catch {
      // The error interceptor already shows it, keep the dialog open so the user can retry.
      this.dialogRef.disableClose = false;
      this.isClosing.set(false);
    }
  }
}
