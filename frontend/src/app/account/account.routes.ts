import { Routes } from '@angular/router';

export default [
  {
    path: '',
    loadComponent: () => import('./account-list/account-list').then((m) => m.AccountList),
  },
  {
    path: 'accounts/:id',
    loadComponent: () => import('./account-detail/account-detail').then((m) => m.AccountDetail),
  },
] satisfies Routes;
