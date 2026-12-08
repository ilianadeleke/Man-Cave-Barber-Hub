import { Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { BackupsCard } from './backups/backups-card';

@Component({
  selector: 'app-admin-dashboard',
  imports: [TranslatePipe, BackupsCard],
  template: `
    <h1>{{ 'admin.title' | translate }}</h1>
    <app-backups-card />
  `,
})
export class AdminDashboard {}
