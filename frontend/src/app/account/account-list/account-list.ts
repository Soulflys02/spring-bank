import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatCard } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { EmptyState } from '../../shared/empty-state/empty-state';
import { Skeleton } from '../../shared/skeleton/skeleton';
import { AccountApi } from '../account-api';
import { DepositDialog } from '../deposit-dialog/deposit-dialog';
import { AccountResponse } from '../../api';
import { IbanPipe } from '../iban-pipe';
import { TransferDialog } from '../transfer-dialog/transfer-dialog';
import { OpenAccountDialog } from '../open-account-dialog/open-account-dialog';

@Component({
  imports: [MatButton, MatCard, MatTableModule, CurrencyPipe, IbanPipe, EmptyState, Skeleton],
  selector: 'app-account-list',
  styleUrl: './account-list.scss',
  templateUrl: './account-list.html',
  host: { class: 'mx-auto grid max-w-3xl gap-6 p-6' },
})
export class AccountList {
  private readonly accountApi = inject(AccountApi);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  protected readonly accountsResource = this.accountApi.list();
  protected readonly displayedColumns = ['name', 'iban', 'balance', 'actions'];

  protected openDeposit(account: AccountResponse) {
    this.dialog
      .open<DepositDialog, AccountResponse, AccountResponse>(DepositDialog, {
        data: account,
        width: '440px',
      })
      .afterClosed()
      .subscribe((updatedAccount) => {
        if (updatedAccount) {
          this.accountsResource.update((accounts) =>
            accounts!.map((shown) => (shown.id === updatedAccount.id ? updatedAccount : shown)),
          );
          this.snackBar.open('Deposit made.', 'Close');
        }
      });
  }

  protected openTransfer(accounts: AccountResponse[]) {
    this.dialog
      .open<TransferDialog, AccountResponse[], AccountResponse>(TransferDialog, {
        data: accounts,
        width: '440px',
      })
      .afterClosed()
      .subscribe((updatedAccount) => {
        if (updatedAccount) {
          this.accountsResource.reload();
          this.snackBar.open('Transfer sent.', 'Close');
        }
      });
  }

  protected openNewAccount() {
    this.dialog
      .open<OpenAccountDialog, undefined, AccountResponse>(OpenAccountDialog, { width: '440px' })
      .afterClosed()
      .subscribe((newAccount) => {
        if (newAccount) {
          this.accountsResource.update((accounts) => [...accounts!, newAccount]);
          this.snackBar.open('Account opened.', 'Close');
        }
      });
  }
}
