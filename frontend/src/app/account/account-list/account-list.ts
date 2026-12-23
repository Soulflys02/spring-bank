import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatCard } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { EmptyState } from '../../shared/empty-state/empty-state';
import { Skeleton } from '../../shared/skeleton/skeleton';
import { AccountApi } from '../account-api';
import { DepositButton } from '../deposit-button/deposit-button';
import { AccountResponse } from '../../api';
import { IbanPipe } from '../iban-pipe';
import { TransferButton } from '../transfer-button/transfer-button';
import { OpenAccountDialog } from '../open-account-dialog/open-account-dialog';
import { RouterLink } from '@angular/router';

@Component({
  imports: [
    MatButton,
    MatCard,
    MatTableModule,
    CurrencyPipe,
    IbanPipe,
    EmptyState,
    Skeleton,
    DepositButton,
    TransferButton,
    RouterLink,
  ],
  selector: 'app-account-list',
  styleUrl: './account-list.scss',
  templateUrl: './account-list.html',
  host: { class: 'flex flex-col gap-6' },
})
export class AccountList {
  private readonly accountApi = inject(AccountApi);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  protected readonly accountsResource = this.accountApi.list();
  protected readonly displayedColumns = ['name', 'iban', 'balance', 'actions'];
  // Two empty rows stand for the accounts until they arrive
  protected readonly rows = computed(() =>
    this.accountsResource.hasValue()
      ? this.accountsResource.value()
      : Array.from<undefined>({ length: 2 }),
  );

  protected replaceAccount(updatedAccount: AccountResponse) {
    this.accountsResource.update((accounts) =>
      accounts!.map((shown) => (shown.id === updatedAccount.id ? updatedAccount : shown)),
    );
  }

  protected openNewAccount() {
    this.dialog
      .open<OpenAccountDialog, undefined, AccountResponse>(OpenAccountDialog)
      .afterClosed()
      .subscribe((newAccount) => {
        if (newAccount) {
          this.accountsResource.update((accounts) => [...accounts!, newAccount]);
          this.snackBar.open('Account opened.', 'Close');
        }
      });
  }
}
