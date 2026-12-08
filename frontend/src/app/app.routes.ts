import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', redirectTo: 'admin', pathMatch: 'full'},
  {
    path: 'admin',
    loadComponent: () => import ('./features/admin/admin-dashboard').then((m) => m.AdminDashboard),
  }
];
