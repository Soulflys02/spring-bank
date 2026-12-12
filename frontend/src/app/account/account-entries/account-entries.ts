import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { AccountResponse } from '../../api';
import { AccountApi } from '../account-api';
import { EmptyState } from '../../shared/empty-state/empty-state';
import { MatButton } from '@angular/material/button';
import { MatTableModule } from '@angular/material/table';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { MatCard } from '@angular/material/card';
import { MatIcon } from '@angular/material/icon';
import { IbanPipe } from '../iban-pipe';
import { Skeleton } from '../../shared/skeleton/skeleton';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';

@Component({
  imports: [
    DatePipe,
    IbanPipe,
    CurrencyPipe,
    EmptyState,
    MatButton,
    MatTableModule,
    MatCard,
    MatIcon,
    Skeleton,
    MatPaginatorModule,
  ],
  selector: 'app-account-entries',
  styleUrl: './account-entries.scss',
  templateUrl: './account-entries.html',
  host: {
    class: 'flex flex-col gap-4',
    '[attr.aria-busy]': 'entriesResource.isLoading()',
  },
})
export class AccountEntries {
  readonly account = input.required<AccountResponse>();
  private readonly accountApi = inject(AccountApi);
  protected readonly page = signal(0);
  protected readonly size = signal(10);
  protected readonly entriesResource = this.accountApi.getEntries(
    () => this.account().id,
    this.page,
    this.size,
  );
  protected readonly displayedColumns = ['date', 'description', 'amount'];
  protected readonly rows = computed(() =>
    this.entriesResource.hasValue()
      ? this.entriesResource.value().content
      : Array.from({ length: this.size() }),
  );
  protected readonly totalElements = linkedSignal<number | undefined, number | undefined>({
    source: () => this.entriesResource.value()?.page.totalElements,
    computation: (total, previous) => total ?? previous?.value,
  });

  protected handlePageEvent(event: PageEvent) {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
  }
}
