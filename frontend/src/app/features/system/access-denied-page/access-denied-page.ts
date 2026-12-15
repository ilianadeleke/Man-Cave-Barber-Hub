import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { dashboardFor } from '../../../core/auth/authorization.config';
import { AuthorizationService } from '../../../core/auth/authorization.service';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { SystemPage } from '../../../shared/components/system-page/system-page';

@Component({
  selector: 'app-access-denied-page',
  imports: [RouterLink, TranslatePipe, SystemPage],
  templateUrl: './access-denied-page.html',
})
export class AccessDeniedPage {
  private readonly authorization = inject(AuthorizationService);
  private readonly errorPages = inject(ErrorPageService);

  readonly role = computed(() => this.authorization.state().role);
  readonly loggedIn = computed(() => this.authorization.state().authenticated);
  readonly dashboard = computed(() => dashboardFor(this.role()));

  // requiredRole is only known when the role guard denied a page (not for an API 403).
  readonly titleKey = computed(() => {
    const required = this.errorPages.context().requiredRole;
    return required ? `system.accessDenied.title.${required}` : 'system.accessDenied.title.generic';
  });

  readonly messageKey = computed(() => {
    const role = this.role();
    if (!role) {
      return this.loggedIn()
        ? 'system.accessDenied.message.noRole'
        : 'system.accessDenied.message.guest';
    }
    if (role === 'BARBER' && this.errorPages.context().requiredRole === 'ADMIN') {
      return 'system.accessDenied.message.barberOnAdminPage';
    }
    return `system.accessDenied.message.${role}`;
  });
}
