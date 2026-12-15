import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { SystemPage } from '../../../shared/components/system-page/system-page';

@Component({
  selector: 'app-offline-page',
  imports: [RouterLink, TranslatePipe, SystemPage],
  templateUrl: './offline-page.html',
  // The browser tells us when the connection is back: reload the page the user was on.
  host: { '(window:online)': 'retry()' },
})
export class OfflinePage {
  private readonly errorPages = inject(ErrorPageService);

  retry(): void {
    this.errorPages.retry();
  }
}
