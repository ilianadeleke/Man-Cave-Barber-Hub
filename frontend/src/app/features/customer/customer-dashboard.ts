import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  imports: [RouterLink, TranslatePipe],
  template: `
    <section class="dashboard">
      <h1>{{ 'authorization.customerDashboard' | translate }}</h1>
      <a routerLink="/customer/book">{{ 'header.bookNow' | translate }}</a>
    </section>
  `,
  styles: ['.dashboard { padding: 24px; }'],
})
export class CustomerDashboard {}
