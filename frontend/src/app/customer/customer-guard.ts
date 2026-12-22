import { inject } from '@angular/core';
import { CanActivateFn, RedirectCommand, Router } from '@angular/router';
import { CustomerApi } from './customer-api';
import { catchError, map, of, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';

export const customerGuard: CanActivateFn = (_route, state) => {
  const customerApi = inject(CustomerApi);
  const router = inject(Router);

  return customerApi.getMe().pipe(
    catchError((error: HttpErrorResponse) =>
      error.status === 404 ? customerApi.create() : throwError(() => error),
    ),
    map(() => true),
    // Keeps the requested address in the browser, so that Retry comes back to it
    catchError(() => of(new RedirectCommand(router.parseUrl('/error'), { browserUrl: state.url }))),
  );
};
