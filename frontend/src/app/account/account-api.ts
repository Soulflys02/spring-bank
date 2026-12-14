import { HttpClient, httpResource } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import {
  AccountResponse,
  OpenAccountRequest,
  PagedModelEntryResponse,
  RenameAccountRequest,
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

  deposit(accountId: string, body: { amount: number }, idempotencyKey: string) {
    return this.http.post<AccountResponse>(`${this.baseUrl}/${accountId}/deposits`, body, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  transfer(accountId: string, body: TransferRequest, idempotencyKey: string) {
    return this.http.post<AccountResponse>(`${this.baseUrl}/${accountId}/transfers`, body, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  openAccount(body: OpenAccountRequest) {
    return this.http.post<AccountResponse>(this.baseUrl, body);
  }

  renameAccount(accountId: string, body: RenameAccountRequest) {
    return this.http.patch<AccountResponse>(`${this.baseUrl}/${accountId}`, body);
  }
}
