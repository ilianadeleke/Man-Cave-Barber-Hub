import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { catchError, map, of } from 'rxjs';
import { AuthorizationService } from '../../../core/auth/authorization.service';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { silentErrors } from '../../../core/errors/error.interceptor';
import { Card } from '../../../shared/components/card/card';
import { SystemPage } from '../../../shared/components/system-page/system-page';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';

const SUGGESTED_SERVICES = 3;

@Component({
  selector: 'app-not-found-page',
  imports: [RouterLink, TranslatePipe, SystemPage, Card, LocalCurrencyPipe],
  templateUrl: './not-found-page.html',
  styleUrl: './not-found-page.css',
})
export class NotFoundPage {
  private readonly authorization = inject(AuthorizationService);

  // Barbers and the admin can't book, so they only get "Back to home".
  readonly canBook = computed(() => {
    const state = this.authorization.state();
    return !state.authenticated || state.role === 'CUSTOMER';
  });

  // Extra on this page: if the catalog fails, the section is hidden instead of showing an error.
  readonly services = toSignal(
    inject(CatalogService)
      .getActiveServices(silentErrors())
      .pipe(
        map((services) => services.slice(0, SUGGESTED_SERVICES)),
        catchError(() => of([])),
      ),
    { initialValue: [] },
  );
}
