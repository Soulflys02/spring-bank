import { HttpClient, httpResource } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import {
  AccountResponse,
  OpenAccountRequest,
  PagedModelEntryResponse,
  TransferRequest,
} from '../api';

@Service()
export class AccountApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/accounts';

  list() {
    return httpResource<AccountResponse[]>(() => this.baseUrl);
  }

  get(accountId: () => string) {
    return httpResource<AccountResponse>(() => `${this.baseUrl}/${accountId()}`);
  }

  getEntries(accountId: () => string, page: () => number, size: () => number) {
    return httpResource<PagedModelEntryResponse>(() => ({
      url: `${this.baseUrl}/${accountId()}/entries`,
      params: { page: page(), size: size() },
    }));
  }

  deposit(accountId: string, body: { amount: number }) {
    return this.http.post<AccountResponse>(`${this.baseUrl}/${accountId}/deposits`, body);
  }

  transfer(accountId: string, body: TransferRequest) {
    return this.http.post<AccountResponse>(`${this.baseUrl}/${accountId}/transfers`, body);
  }

  openAccount(body: OpenAccountRequest) {
    return this.http.post<AccountResponse>(this.baseUrl, body);
  }
}
