import { HttpClient, HttpContext, httpResource } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { CustomerResponse } from '../api';
import { HANDLED_ERROR_STATUSES } from '../core/error-interceptor';

@Service()
export class CustomerApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/customers';

  getMe(): Observable<CustomerResponse> {
    return this.http.get<CustomerResponse>(`${this.baseUrl}/me`, {
      context: new HttpContext().set(HANDLED_ERROR_STATUSES, [404]),
    });
  }

  create(): Observable<CustomerResponse> {
    return this.http.post<CustomerResponse>(this.baseUrl, null);
  }

  profile() {
    return httpResource<CustomerResponse>(() => `${this.baseUrl}/me`);
  }

  close() {
    return this.http.delete<void>(`${this.baseUrl}/me`);
  }
}
