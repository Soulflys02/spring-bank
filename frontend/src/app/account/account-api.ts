import { HttpClient, HttpContext, httpResource } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import {
  AccountResponse,
  ExportEntriesData,
  OpenAccountRequest,
  PagedModelEntryResponse,
  RenameAccountRequest,
  TransferRequest,
} from '../api';
import { HANDLED_ERROR_STATUSES } from '../core/error-interceptor';

@Service()
export class AccountApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/accounts';

  list() {
    return httpResource<AccountResponse[]>(() => this.baseUrl);
  }

  get(accountId: () => string) {
    return httpResource<AccountResponse>(() => ({
      url: `${this.baseUrl}/${accountId()}`,
      context: new HttpContext().set(HANDLED_ERROR_STATUSES, [404]),
    }));
  }

  getEntries(accountId: () => string, page: () => number, size: () => number) {
    return httpResource<PagedModelEntryResponse>(() => ({
      url: `${this.baseUrl}/${accountId()}/entries`,
      params: { page: page(), size: size() },
    }));
  }

  exportEntries(accountId: string, period: ExportEntriesData['query']) {
    return this.http.get(`${this.baseUrl}/${accountId}/entries/export`, {
      params: period,
      responseType: 'blob',
    });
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

  closeAccount(accountId: string) {
    return this.http.delete<void>(`${this.baseUrl}/${accountId}`);
  }
}
