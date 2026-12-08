import { Component } from '@angular/core';
import { BackupsCard } from './backups/backups-card';

@Component({
  selector: 'app-admin-dashboard',
  imports: [BackupsCard],
  template: `
    <h1>Admin dashboard</h1>
    <app-backups-card />
  `,
})
export class AdminDashboard {}
