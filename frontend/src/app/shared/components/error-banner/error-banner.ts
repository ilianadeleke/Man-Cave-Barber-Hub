import { Component, computed, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { AppError, shortReference } from '../../../core/errors/app-error';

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
