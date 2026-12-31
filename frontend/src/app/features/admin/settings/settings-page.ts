import { Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { BillingSettingsForm } from './billing/billing-settings-form';
import { BusinessHoursForm } from './business-hours/business-hours-form';
import { CancellationPolicyForm } from './cancellation-policy/cancellation-policy-form';

/**
 * Admin settings. Each section expands; Billing > Invoices holds the shop's billing information (MCBH-58).
 * Add other settings (opening hours, notifications...) as new sections.
 */
@Component({
  selector: 'app-settings-page',
  imports: [TranslatePipe, BillingSettingsForm, BusinessHoursForm, CancellationPolicyForm],
  templateUrl: './settings-page.html',
  styleUrl: './settings-page.css',
})
export class SettingsPage {}
