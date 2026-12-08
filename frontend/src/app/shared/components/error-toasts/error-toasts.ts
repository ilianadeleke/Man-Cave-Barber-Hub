import { Component, inject } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { shortReference } from '../../../core/errors/app-error';
import { ErrorService } from '../../../core/errors/error.service';

/**
 * Shows the messages from ErrorService. Placed once in app.html; you don't need to add it to your page.
 * Messages stay until the user closes them, so screen-reader and slower readers don't miss them.
 */
@Component({
  imports: [TranslatePipe],
  selector: 'app-error-toasts',
  styleUrl: './error-toasts.css',
  templateUrl: './error-toasts.html',
})
export class ErrorToasts {
  protected readonly errors = inject(ErrorService);
  protected readonly shortReference = shortReference;
}
