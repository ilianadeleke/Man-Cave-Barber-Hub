import { Component, input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

import { TranslatePipe } from '@ngx-translate/core';
import { LanguageSwitcher } from '../language-switcher/language-switcher';
@Component({
  imports: [RouterLink, RouterLinkActive, TranslatePipe, LanguageSwitcher],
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

    { label: 'nav.home', path: '/' },
    { label: 'nav.services', path: '/services' },
    { label: 'nav.about', path: '/about' },
    { label: 'nav.contact', path: '/contact' },
  ];

}

