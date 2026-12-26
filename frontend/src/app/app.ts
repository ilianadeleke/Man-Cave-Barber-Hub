import { Component, ElementRef, inject, viewChild } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

import { ShopInfoService } from './core/billing/shop-info.service';
import { Header } from './shared/components/header/header';
import { Footer } from './shared/components/footer/footer';
import { ErrorToasts } from './shared/components/error-toasts/error-toasts';

@Component({
  imports: [RouterOutlet, TranslatePipe, Header, Footer, ErrorToasts],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly main = viewChild.required<ElementRef<HTMLElement>>('main');

  constructor() {
    inject(ShopInfoService).load();
  }

  skipToContent(event: Event): void {
    event.preventDefault();
    this.main().nativeElement.focus();
  }
}
