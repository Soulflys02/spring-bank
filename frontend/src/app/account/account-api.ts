import { httpResource } from '@angular/common/http';
import { Service } from '@angular/core';
import { AccountResponse } from '../api';

@Service()
export class AccountApi {
  private readonly baseUrl = '/api/v1/accounts';

  list() {
    return httpResource<AccountResponse[]>(() => this.baseUrl);
  }
}
