import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslatePipe } from '@ngx-translate/core';
import { map } from 'rxjs';
import { LanguageService } from '../../../core/i18n/language.service';
import { AuthShell } from '../auth-shell/auth-shell';

@Component({
  imports: [RouterLink, TranslatePipe, AuthShell],
  selector: 'app-login-page',
  styleUrls: ['../auth-form.css', './login-page.css'],
  templateUrl: './login-page.html',
})
export class LoginPage {
  private auth = inject(AuthService);
  private language = inject(LanguageService);
  private route = inject(ActivatedRoute);

  private readonly email = this.route.snapshot.queryParamMap.get('email') ?? undefined;

  readonly failed = toSignal(this.auth.error$.pipe(map(() => true)), { initialValue: false });

  logIn(): void {
    this.redirect(this.email ? { login_hint: this.email } : {});
  }

  logInWithGoogle(): void {
    this.redirect({ connection: 'google-oauth2' });
  }

  private redirect(params: Record<string, string>): void {
    this.auth
      .loginWithRedirect({
        appState: { target: '/welcome' },
        authorizationParams: { ui_locales: this.language.current(), ...params },
      })
      .subscribe();
  }
}
