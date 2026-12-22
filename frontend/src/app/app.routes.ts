import { Routes } from '@angular/router';
import { customerGuard } from './customer/customer-guard';
import { CustomerLayout } from './customer/customer-layout/customer-layout';

export const routes: Routes = [
  {
    // Outside the customer space, whose guard would refuse a closed customer
    path: 'closed',
    loadComponent: () =>
      import('./customer/customer-closed/customer-closed').then((m) => m.CustomerClosed),
  },
  {
    // Outside the customer space, whose guard redirects here when it fails
    path: 'error',
    loadComponent: () => import('./core/error-page/error-page').then((m) => m.ErrorPage),
  },
  {
    path: '',
    component: CustomerLayout,
    canActivate: [customerGuard],
    children: [
      { path: 'profile', loadChildren: () => import('./customer/customer.routes') },
      { path: '', loadChildren: () => import('./account/account.routes') },
    ],
  },
  {
    path: '**',
    loadComponent: () => import('./core/not-found/not-found').then((m) => m.NotFound),
  },
];
