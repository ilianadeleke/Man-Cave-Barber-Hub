import { Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  imports: [TranslatePipe],
  template: `
    <section class="dashboard">
      <h1>{{ 'authorization.barberDashboard' | translate }}</h1>
    </section>
  `,
  styles: ['.dashboard { padding: 24px; }'],
})
export class BarberDashboard {}
