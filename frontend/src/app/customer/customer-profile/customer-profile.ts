import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIcon } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { EmptyState } from '../../shared/empty-state/empty-state';
import { Skeleton } from '../../shared/skeleton/skeleton';
import { CustomerApi } from '../customer-api';
import Keycloak from 'keycloak-js';

@Component({
  imports: [MatButton, MatCardModule, MatIcon, RouterLink, EmptyState, Skeleton],
  selector: 'app-customer-profile',
  templateUrl: './customer-profile.html',
})
export class CustomerProfile {
  private readonly customerApi = inject(CustomerApi);
  private readonly keycloak = inject(Keycloak);
  protected readonly customerResource = this.customerApi.profile();

  protected changePassword(): void {
    this.keycloak.login({ action: 'UPDATE_PASSWORD', redirectUri: window.location.href });
  }

  protected editProfile(): void {
    this.keycloak.login({ action: 'UPDATE_PROFILE', redirectUri: window.location.href });
  }
}
