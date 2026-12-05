import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  imports: [RouterLink],
  selector: 'app-footer',
  styleUrl: './footer.css',
  templateUrl: './footer.html',
})
export class Footer {
  year = new Date().getFullYear();

  links = [
    { label: 'Services', path: '/services' },
    { label: 'Barbers', path: '/barbers' },
    { label: 'Book', path: '/book' },
    { label: 'Log in', path: '/login' },
  ];
}
