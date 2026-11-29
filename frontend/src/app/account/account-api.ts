import { httpResource } from '@angular/common/http';
import { Service } from '@angular/core';
import { AccountResponse } from '../api/model/account-response';

@Service()
export class AccountApi {
  private readonly baseUrl = '/api/v1/accounts';

  list() {
    return httpResource<AccountResponse[]>(() => this.baseUrl);
  }
}
