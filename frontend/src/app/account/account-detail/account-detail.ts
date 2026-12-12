import { CurrencyPipe } from '@angular/common';
import { Component, inject, input } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { EmptyState } from '../../shared/empty-state/empty-state';
import { Skeleton } from '../../shared/skeleton/skeleton';
import { AccountApi } from '../account-api';
import { IbanPipe } from '../iban-pipe';
import { MatCardModule } from '@angular/material/card';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatIcon } from '@angular/material/icon';
import { DepositButton } from '../deposit-button/deposit-button';
import { TransferButton } from '../transfer-button/transfer-button';
import { RouterLink } from '@angular/router';
import { AccountEntries } from '../account-entries/account-entries';

@Component({
  imports: [
    MatButton,
    CurrencyPipe,
    IbanPipe,
    EmptyState,
    Skeleton,
    MatCardModule,
    MatIcon,
    DepositButton,
    TransferButton,
    RouterLink,
    AccountEntries,
  ],
  selector: 'app-account-detail',
  styleUrl: './account-detail.scss',
  templateUrl: './account-detail.html',
  host: { class: 'flex flex-col gap-6' },
})
export class AccountDetail {
  readonly id = input.required<string>();
  private readonly accountApi = inject(AccountApi);
  private readonly clipboard = inject(Clipboard);
  private readonly snackBar = inject(MatSnackBar);
  protected readonly accountResource = this.accountApi.get(this.id);

  protected copyIban(iban: string): void {
    if (this.clipboard.copy(iban)) {
      this.snackBar.open('IBAN copied.', 'Close');
    }
  }
}
