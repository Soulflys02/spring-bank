import { Routes } from '@angular/router';

export default [
  {
    path: '',
    title: 'My profile - Spring Bank',
    loadComponent: () =>
      import('./customer-profile/customer-profile').then((m) => m.CustomerProfile),
  },
] satisfies Routes;
