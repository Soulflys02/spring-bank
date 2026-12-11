import { Component, inject, input, output } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AccountResponse } from '../../api';
import { DepositDialog } from '../deposit-dialog/deposit-dialog';

@Component({
  imports: [MatButton],
  selector: 'app-deposit-button',
  template: `<button matButton="outlined" data-testid="deposit" (click)="open()">Deposit</button>`,
})
export class DepositButton {
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  readonly account = input.required<AccountResponse>();
  readonly deposited = output<AccountResponse>();

  protected open() {
    this.dialog
      .open<DepositDialog, AccountResponse, AccountResponse>(DepositDialog, {
        data: this.account(),
        width: '440px',
      })
      .afterClosed()
      .subscribe((updatedAccount) => {
        if (updatedAccount) {
          this.snackBar.open('Deposit made.', 'Close');
          this.deposited.emit(updatedAccount);
        }
      });
  }
}
