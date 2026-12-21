import { Component, computed, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIcon } from '@angular/material/icon';
import { Router, RouterLink } from '@angular/router';
import { EmptyState } from '../../shared/empty-state/empty-state';
import { Skeleton } from '../../shared/skeleton/skeleton';
import { CustomerApi } from '../customer-api';
import Keycloak from 'keycloak-js';
import { MatDialog } from '@angular/material/dialog';
import { CloseCustomerDialog } from '../close-customer-dialog/close-customer-dialog';
import { AccountApi } from '../../account/account-api';

@Component({
  imports: [MatButton, MatCardModule, MatIcon, RouterLink, EmptyState, Skeleton],
  selector: 'app-customer-profile',
  styleUrl: './customer-profile.scss',
  templateUrl: './customer-profile.html',
})
export class CustomerProfile {
  private readonly customerApi = inject(CustomerApi);
  private readonly accountApi = inject(AccountApi);
  private readonly keycloak = inject(Keycloak);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  protected readonly customerResource = this.customerApi.profile();
  protected readonly accountsResource = this.accountApi.list();
  protected readonly hasMoney = computed(
    () =>
      this.accountsResource.hasValue() &&
      this.accountsResource.value().some((account) => account.balance > 0),
  );

  protected changePassword(): void {
    this.keycloak.login({ action: 'UPDATE_PASSWORD', redirectUri: window.location.href });
  }

  protected editProfile(): void {
    this.keycloak.login({ action: 'UPDATE_PROFILE', redirectUri: window.location.href });
  }

  protected openCloseCustomer(): void {
    this.dialog
      .open<CloseCustomerDialog, void, boolean>(CloseCustomerDialog, {
        width: '440px',
      })
      .afterClosed()
      .subscribe((closed) => {
        if (closed) {
          this.router.navigateByUrl('/closed');
        }
      });
  }
}
