import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatCard } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { EmptyState } from '../shared/empty-state';
import { Skeleton } from '../shared/skeleton';
import { AccountApi } from './account-api';

@Component({
  imports: [MatButton, MatCard, MatTableModule, CurrencyPipe, EmptyState, Skeleton],
  selector: 'app-account-list',
  styleUrl: './account-list.scss',
  templateUrl: './account-list.html',
  host: { class: 'mx-auto grid max-w-3xl gap-6 p-6' },
})
export class AccountList {
  private readonly accountApi = inject(AccountApi);
  protected readonly accountsResource = this.accountApi.list();
  protected readonly displayedColumns = ['iban', 'balance'];
}
