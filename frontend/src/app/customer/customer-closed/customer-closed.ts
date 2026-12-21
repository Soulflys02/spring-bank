import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatToolbar } from '@angular/material/toolbar';
import Keycloak from 'keycloak-js';
import { EmptyState } from '../../shared/empty-state/empty-state';

@Component({
  imports: [MatButton, MatToolbar, EmptyState],
  selector: 'app-customer-closed',
  templateUrl: './customer-closed.html',
})
export class CustomerClosed {
  private readonly keycloak = inject(Keycloak);

  protected signIn(): void {
    // Back to the root, so that someone who registers again does not land on this page
    this.keycloak.login({ redirectUri: window.location.origin });
  }
}
