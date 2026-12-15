import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { SystemPage } from '../../../shared/components/system-page/system-page';

@Component({
  selector: 'app-server-error-page',
  imports: [RouterLink, TranslatePipe, SystemPage],
  templateUrl: './server-error-page.html',
})
export class ServerErrorPage {
  private readonly errorPages = inject(ErrorPageService);

  retry(): void {
    this.errorPages.retry();
  }
}
