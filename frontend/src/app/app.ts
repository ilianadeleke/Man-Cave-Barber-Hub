import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { Header } from './shared/components/header/header';
import { Footer } from './shared/components/footer/footer';
import { ErrorToasts } from './shared/components/error-toasts/error-toasts';

@Component({
  imports: [RouterOutlet, Header, Footer, ErrorToasts],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  constructor() {
    inject(AuthService);
  }
}
