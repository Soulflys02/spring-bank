import { Component, inject, input, output } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AccountResponse } from '../../api';
import { TransferDialog } from '../transfer-dialog/transfer-dialog';

@Component({
  imports: [MatButton],
  selector: 'app-transfer-button',
  template: `<button matButton="filled" data-testid="new-transfer" (click)="open()">
    New transfer
  </button>`,
})
export class TransferButton {
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  readonly accounts = input.required<AccountResponse[]>();
  readonly transferred = output<AccountResponse>();

  protected open() {
    this.dialog
      .open<TransferDialog, AccountResponse[], AccountResponse>(TransferDialog, {
        data: this.accounts(),
        width: '440px',
      })
      .afterClosed()
      .subscribe((updatedFromAccount) => {
        if (updatedFromAccount) {
          this.snackBar.open('Transfer sent.', 'Close');
          this.transferred.emit(updatedFromAccount);
        }
      });
  }
}
