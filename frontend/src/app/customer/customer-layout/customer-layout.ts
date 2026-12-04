import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatToolbar } from '@angular/material/toolbar';
import { RouterOutlet } from '@angular/router';
import Keycloak from 'keycloak-js';

@Component({
  imports: [RouterOutlet, MatToolbar, MatButton],
  selector: 'app-customer-layout',
  styleUrl: './customer-layout.scss',
  templateUrl: './customer-layout.html',
})
export class CustomerLayout {
  private readonly keycloak = inject(Keycloak);
  protected readonly userName = this.keycloak.tokenParsed?.['name'];

  protected logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }

  protected openProfile(): void {
    this.keycloak.accountManagement();
  }
}
