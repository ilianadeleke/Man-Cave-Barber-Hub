import { Component, input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
@Component({
  imports: [RouterLink, RouterLinkActive],
  selector: 'app-header',
  styleUrl: './header.css',
  templateUrl: './header.html',
})
export class Header {
//////////// THIS  WILL HAVE TO BE CHANGED ONCE AUTH0 is updated////////////
  isLoggedIn = input(false);
  userName = input('');
  logout = output<void>();
  //////////// //////////////////////// //////////////////////// ////////////
  navLinks = [
    { label: 'Home', path: '/' },
    { label: 'Services', path: '/services' },
    { label: 'About us', path: '/about' },
    { label: 'Contact us', path: '/contact' },
  ];

}

