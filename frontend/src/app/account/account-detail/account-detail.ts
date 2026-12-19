import { CurrencyPipe } from '@angular/common';
import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  Injector,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { EmptyState } from '../../shared/empty-state/empty-state';
import { Skeleton } from '../../shared/skeleton/skeleton';
import { AccountApi } from '../account-api';
import { IbanPipe } from '../iban-pipe';
import { MatCardModule } from '@angular/material/card';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatIcon } from '@angular/material/icon';
import { MatMenuModule, MatMenuTrigger } from '@angular/material/menu';
import { DepositButton } from '../deposit-button/deposit-button';
import { TransferButton } from '../transfer-button/transfer-button';
import { Router, RouterLink } from '@angular/router';
import { AccountEntries } from '../account-entries/account-entries';
import { MatInputModule } from '@angular/material/input';
import { AccountResponse, RenameAccountRequest } from '../../api';
import { form, FormRoot, FormField } from '@angular/forms/signals';
import { accountNameSchema } from '../account-name-schema';
import { firstValueFrom } from 'rxjs';
import { MatDialog } from '@angular/material/dialog';
import { CloseAccountDialog } from '../close-account-dialog/close-account-dialog';

@Component({
  imports: [
    MatButtonModule,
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
    MatInputModule,
    FormRoot,
    FormField,
    MatMenuModule,
  ],
  selector: 'app-account-detail',
  styleUrl: './account-detail.scss',
  templateUrl: './account-detail.html',
  host: { class: 'flex flex-col gap-6' },
})
export class AccountDetail {
  readonly id = input.required<string>();
  private readonly accountApi = inject(AccountApi);
  private readonly injector = inject(Injector);
  private readonly clipboard = inject(Clipboard);
  private readonly snackBar = inject(MatSnackBar);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly renameModel = signal<RenameAccountRequest>({ name: '' });
  protected readonly accountResource = this.accountApi.get(this.id);
  protected readonly isRenaming = signal(false);
  private readonly nameInput = viewChild<ElementRef<HTMLInputElement>>('nameInput');
  private readonly menuTrigger = viewChild(MatMenuTrigger);
  private readonly entries = viewChild(AccountEntries);
  protected readonly renameForm = form(this.renameModel, accountNameSchema, {
    submission: {
      action: async (field) => {
        try {
          const name = field().value().name.trim();
          const updatedAccount = await firstValueFrom(
            this.accountApi.renameAccount(this.id(), { name }),
          );
          this.accountResource.set(updatedAccount);
          this.closeRename();
        } catch {
          // The error interceptor already shows it, keep the form open so the user can retry.
        }
      },
    },
  });

  protected copyIban(iban: string): void {
    if (this.clipboard.copy(iban)) {
      this.snackBar.open('IBAN copied.', 'Close');
    }
  }

  protected refreshAfterOperation(account: AccountResponse): void {
    this.accountResource.set(account);
    this.entries()!.reload();
  }

  protected openCloseAccount(): void {
    this.dialog
      .open<CloseAccountDialog, AccountResponse, boolean>(CloseAccountDialog, {
        data: this.accountResource.value()!,
        width: '440px',
        restoreFocus: false,
      })
      .afterClosed()
      .subscribe((closed) => {
        if (closed) {
          this.snackBar.open('Account closed.', 'Close');
          this.router.navigateByUrl('/');
        } else {
          this.menuTrigger()!.focus();
        }
      });
  }

  protected openRename(): void {
    this.renameForm().reset({ name: this.accountResource.value()!.name });
    this.isRenaming.set(true);
    afterNextRender(() => this.nameInput()!.nativeElement.focus(), { injector: this.injector });
  }

  protected closeRename(): void {
    this.isRenaming.set(false);
    this.menuTrigger()!.focus();
  }
}
