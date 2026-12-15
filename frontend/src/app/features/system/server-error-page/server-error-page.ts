import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { shortReference } from '../../../core/errors/app-error';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { SystemPage } from '../../../shared/components/system-page/system-page';

@Component({
  selector: 'app-server-error-page',
  imports: [RouterLink, TranslatePipe, SystemPage],
  templateUrl: './server-error-page.html',
  styleUrl: './server-error-page.css',
})
export class ServerErrorPage {
  private readonly errorPages = inject(ErrorPageService);

  // Null when the page was opened without a failed request, e.g. by visiting /server-error.
  protected readonly code = computed(() => this.errorPages.context().status?.toString() ?? null);
  protected readonly reference = computed(() =>
    shortReference(this.errorPages.context().requestId),
  );

  retry(): void {
    this.errorPages.retry();
  }
}
