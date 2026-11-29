import { Routes } from '@angular/router';
import { customerGuard } from './customer/customer-guard';
import { CustomerLayout } from './customer/customer-layout';
import { AccountList } from './account/account-list';

export const routes: Routes = [
  {
    path: '',
    component: CustomerLayout,
    canActivate: [customerGuard],
    children: [
      {
        path: '',
        component: AccountList,
      },
    ],
  },
];
