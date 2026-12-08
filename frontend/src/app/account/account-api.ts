import { HttpClient, httpResource } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { AccountResponse, OpenAccountRequest, TransferRequest } from '../api';

@Service()
export class AccountApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/accounts';

  list() {
    return httpResource<AccountResponse[]>(() => this.baseUrl);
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
