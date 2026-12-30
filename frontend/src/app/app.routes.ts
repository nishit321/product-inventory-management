import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    title: 'Product Inventory',
    loadComponent: () =>
      import('./features/inventory/dashboard/dashboard').then((m) => m.Dashboard),
  },
  { path: '**', redirectTo: '' },
];
