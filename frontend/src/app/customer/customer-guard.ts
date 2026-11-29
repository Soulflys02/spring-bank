import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { CustomerApi } from './customer-api';
import { catchError, map, of, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';

export const customerGuard: CanActivateFn = () => {
  const customerApi = inject(CustomerApi);

  return customerApi.getMe().pipe(
    catchError((error: HttpErrorResponse) =>
      error.status === 404 ? customerApi.create() : throwError(() => error),
    ),
    map(() => true),
    catchError(() => of(false)),
  );
};
