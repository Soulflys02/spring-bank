import { Routes } from '@angular/router';
import { customerGuard } from './customer/customer-guard';
import { CustomerLayout } from './customer/customer-layout/customer-layout';

export const routes: Routes = [
  {
    path: '',
    component: CustomerLayout,
    canActivate: [customerGuard],
    loadChildren: () => import('./account/account.routes'),
  },
];
