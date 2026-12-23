import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatToolbar } from '@angular/material/toolbar';
import { RouterLink, RouterOutlet } from '@angular/router';
import Keycloak from 'keycloak-js';

@Component({
  imports: [RouterOutlet, MatToolbar, MatButton, RouterLink, MatMenuModule, MatIcon],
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
}
