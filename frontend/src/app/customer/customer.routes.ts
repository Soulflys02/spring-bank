import { Routes } from '@angular/router';

export default [
  {
    path: '',
    loadComponent: () =>
      import('./customer-profile/customer-profile').then((m) => m.CustomerProfile),
  },
] satisfies Routes;
