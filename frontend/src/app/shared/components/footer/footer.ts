import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

import { TranslatePipe } from '@ngx-translate/core';

@Component({
  imports: [RouterLink, TranslatePipe],
  selector: 'app-footer',
  styleUrl: './footer.css',
  templateUrl: './footer.html',
})
export class Footer {
  year = new Date().getFullYear();

  links = [

    { label: 'nav.services', path: '/services' },
    { label: 'nav.barbers', path: '/barbers' },
    { label: 'nav.book', path: '/book' },
    { label: 'nav.login', path: '/login' },
  ];
}
