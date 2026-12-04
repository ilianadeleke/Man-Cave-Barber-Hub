import { Routes } from '@angular/router';

import { EmployeeManagement } from './features/employees/employee-management/employee-management';

export const routes: Routes = [
  {
    path: 'admin/employees',
    component: EmployeeManagement,
  },
];
