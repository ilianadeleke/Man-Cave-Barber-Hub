import {
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslatePipe } from '@ngx-translate/core';
import { LanguageSwitcher } from '../language-switcher/language-switcher';
import { HEADER_LINKS } from '../../../core/auth/authorization.config';
import { AuthorizationService } from '../../../core/auth/authorization.service';

export const NAV_CLEARANCE = 40;

@Component({
  imports: [RouterLink, RouterLinkActive, TranslatePipe, LanguageSwitcher],
  selector: 'app-header',
  host: { '(keydown.escape)': 'closeMenu()' },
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
  readonly shortName = computed(() => this.userName().split('@')[0]);
  readonly stacked = signal(false);
  readonly menuOpen = signal(false);
  private readonly menuToggle = viewChild.required<ElementRef<HTMLButtonElement>>('menuToggle');
  private readonly header = viewChild.required<ElementRef<HTMLElement>>('header');
  private readonly brand = viewChild.required<ElementRef<HTMLElement>>('brand');
  private readonly nav = viewChild.required<ElementRef<HTMLElement>>('nav');
  private readonly actions = viewChild.required<ElementRef<HTMLElement>>('actions');

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      if (typeof ResizeObserver === 'undefined') return;
      const observer = new ResizeObserver(() => this.updateLayout());
      for (const element of [this.header(), this.brand(), this.nav(), this.actions()]) {
        observer.observe(element.nativeElement);
      }
      destroyRef.onDestroy(() => observer.disconnect());
    });
  }

  private updateLayout(): void {
    const header = this.header().nativeElement;
    const style = getComputedStyle(header);
    const available =
      header.clientWidth - parseFloat(style.paddingLeft) - parseFloat(style.paddingRight);
    const side = Math.max(this.brand().nativeElement.offsetWidth, this.actionsWidth());
    const needed = this.nav().nativeElement.offsetWidth + 2 * (side + NAV_CLEARANCE);
    this.stacked.set(needed > available);
  }

  private actionsWidth(): number {
    const actions = this.actions().nativeElement;
    const items = Array.from(actions.children) as HTMLElement[];
    const gaps = parseFloat(getComputedStyle(actions).columnGap) * (items.length - 1);
    return items.reduce(
      (total, item) =>
        total +
        (item.classList.contains('greeting')
          ? parseFloat(getComputedStyle(item).maxWidth)
          : item.offsetWidth),
      gaps,
    );
  }

  toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  closeMenu(): void {
    if (!this.menuOpen()) return;
    this.menuOpen.set(false);
    const toggle = this.menuToggle().nativeElement;
    if (toggle.getClientRects().length) toggle.focus();
  }

  logout(): void {
    this.auth.logout({ logoutParams: { returnTo: window.location.origin } }).subscribe();
  }
}
