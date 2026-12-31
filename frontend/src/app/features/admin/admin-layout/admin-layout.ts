import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

/**
 * Admin pages with the side nav from Figma ("07 Analytics Dashboard").
 * Add a link here when an admin page exists (Analytics, Services and Pricing, Employees, Rewards).
 * Settings stays pinned at the bottom-left.
 */
@Component({
  selector: 'app-admin-layout',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, TranslatePipe],
  templateUrl: './admin-layout.html',
  styleUrl: './admin-layout.css',
})
export class AdminLayout {
  readonly links = [
    { label: 'admin.nav.dashboard', path: '/admin' },
    { label: 'admin.nav.services', path: '/admin/services' },
    { label: 'admin.nav.employees', path: '/admin/employees' },
    { label: 'admin.nav.rewards', path: '/admin/rewards' },
    { label: 'admin.nav.invoices', path: '/admin/invoices' },
  ];
}
