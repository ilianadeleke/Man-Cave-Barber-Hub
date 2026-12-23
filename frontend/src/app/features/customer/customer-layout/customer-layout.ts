import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

// Same side menu as the barber area (barber-layout), for the customer's pages.
@Component({
  selector: 'app-customer-layout',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, TranslatePipe],
  templateUrl: './customer-layout.html',
  styleUrl: './customer-layout.css',
})
export class CustomerLayout {
  readonly links = [
    { label: 'customer.nav.book', path: '/customer/book' },
    { label: 'customer.nav.account', path: '/customer' },
  ];
}
