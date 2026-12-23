import { Routes } from '@angular/router';

export default [
  {
    path: '',
    title: 'Your accounts - Spring Bank',
    loadComponent: () => import('./account-list/account-list').then((m) => m.AccountList),
  },
  {
    path: 'accounts/:id',
    title: 'Account details - Spring Bank',
    loadComponent: () => import('./account-detail/account-detail').then((m) => m.AccountDetail),
  },
] satisfies Routes;
