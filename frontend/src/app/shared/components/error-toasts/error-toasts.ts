import { Component, inject } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { shortReference } from '../../../core/errors/app-error';
import { ErrorService } from '../../../core/errors/error.service';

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
