import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslatePipe } from '@ngx-translate/core';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { LanguageService } from '../../../core/i18n/language.service';
import { SystemPage } from '../../../shared/components/system-page/system-page';

@Component({
  selector: 'app-session-expired-page',
  imports: [RouterLink, TranslatePipe, SystemPage],
  templateUrl: './session-expired-page.html',
})
export class SessionExpiredPage {
  private readonly auth = inject(AuthService);
  private readonly language = inject(LanguageService);
  private readonly errorPages = inject(ErrorPageService);

  // After login, Auth0 brings the user back to the page they were on.
  logIn(): void {
    this.auth
      .loginWithRedirect({
        appState: { target: this.errorPages.context().returnUrl },
        authorizationParams: { ui_locales: this.language.current() },
      })
      .subscribe();
  }
}
