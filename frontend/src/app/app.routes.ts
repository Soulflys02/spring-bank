import { Routes } from '@angular/router';
import { customerGuard } from './customer/customer-guard';

export const routes: Routes = [
  {
    // Outside the customer space, whose guard would refuse a closed customer
    path: 'closed',
    title: 'Customer account closed - Spring Bank',
    loadComponent: () =>
      import('./customer/customer-closed/customer-closed').then((m) => m.CustomerClosed),
  },
  {
    // Outside the customer space, whose guard redirects here when it fails
    path: 'error',
    title: 'Loading error - Spring Bank',
    loadComponent: () => import('./core/error-page/error-page').then((m) => m.ErrorPage),
  },
  {
    path: '',
    loadComponent: () =>
      import('./customer/customer-layout/customer-layout').then((m) => m.CustomerLayout),
    canActivate: [customerGuard],
    children: [
      { path: 'profile', loadChildren: () => import('./customer/customer.routes') },
      { path: '', loadChildren: () => import('./account/account.routes') },
    ],
  },
  {
    path: '**',
    title: 'Page not found - Spring Bank',
    loadComponent: () => import('./core/not-found/not-found').then((m) => m.NotFound),
  },
];
