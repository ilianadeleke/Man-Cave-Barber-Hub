
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { filter, map, startWith } from 'rxjs';

import { Header } from './shared/components/header/header';
import { Footer } from './shared/components/footer/footer';
import { ErrorToasts } from './shared/components/error-toasts/error-toasts';

@Component({
  imports: [
    RouterOutlet,
    Header,
    Footer,
    TranslatePipe,
    ErrorToasts
  ],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly router = inject(Router);

  readonly accessDenied = toSignal(
    this.router.events.pipe(
      filter(
        (event): event is NavigationEnd =>
          event instanceof NavigationEnd
      ),
      map((event) => event.urlAfterRedirects),
      startWith(this.router.url),
      map(
        (url) =>
          this.router.parseUrl(url)
            .queryParams['accessDenied'] === '1'
      ),
    ),
    { initialValue: false }
  );
}
