import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslatePipe } from '@ngx-translate/core';
import { LanguageSwitcher } from '../language-switcher/language-switcher';
import { HEADER_LINKS } from '../../../core/auth/authorization.config';
import { AuthorizationService } from '../../../core/auth/authorization.service';

@Component({
  imports: [RouterLink, RouterLinkActive, TranslatePipe, LanguageSwitcher],
  selector: 'app-header',
  styleUrl: './header.css',
  templateUrl: './header.html',
})
export class Header {
  private readonly auth = inject(AuthService);
  readonly authorization = inject(AuthorizationService);
  readonly navLinks = computed(() =>
    HEADER_LINKS.filter((link) => this.authorization.allows(link.path)),
  );
  readonly isLoggedIn = computed(() => this.authorization.state().authenticated);
  readonly userName = computed(() => this.authorization.state().name);

  logout(): void {
    this.auth.logout({ logoutParams: { returnTo: window.location.origin } }).subscribe();
  }
}
