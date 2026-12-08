import { Component, computed, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { AppError, shortReference } from '../../../core/errors/app-error';

/**
 * An error message at the top of a form, for a save that failed.
 * Use it with silentErrors() on the request, so the same error isn't also shown as a toast:
 *
 *   <app-error-banner [error]="saveError()" (dismissed)="saveError.set(null)" />
 *
 * Errors for a single field (fieldErrors) are shown next to the field instead (SEC-01).
 */
@Component({
  imports: [TranslatePipe],
  selector: 'app-error-banner',
  styleUrl: './error-banner.css',
  templateUrl: './error-banner.html',
})
export class ErrorBanner {
  readonly error = input<AppError | null>(null);
  readonly dismissed = output<void>();

  protected readonly reference = computed(() => shortReference(this.error()?.requestId ?? null));
}
