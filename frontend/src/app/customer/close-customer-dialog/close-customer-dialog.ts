import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { firstValueFrom } from 'rxjs';
import { CustomerApi } from '../customer-api';

@Component({
  imports: [MatDialogModule, MatButtonModule],
  selector: 'app-close-customer-dialog',
  styleUrl: './close-customer-dialog.scss',
  templateUrl: './close-customer-dialog.html',
})
export class CloseCustomerDialog {
  private readonly dialogRef = inject(MatDialogRef<CloseCustomerDialog, boolean>);
  private readonly customerApi = inject(CustomerApi);
  protected readonly isClosing = signal(false);

  protected async close(): Promise<void> {
    // The server may still make the closure: closing the dialog now would hide its result.
    this.dialogRef.disableClose = true;
    this.isClosing.set(true);
    try {
      await firstValueFrom(this.customerApi.close());
      this.dialogRef.close(true);
    } catch {
      // The error interceptor already shows it, keep the dialog open so the user can retry.
      this.dialogRef.disableClose = false;
      this.isClosing.set(false);
    }
  }
}
