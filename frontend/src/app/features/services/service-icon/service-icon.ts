import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { ServiceCategory } from '../../../core/catalog/catalog.models';

/** Line icon for a service category. Decorative: the card already names the service. */
@Component({
  selector: 'app-service-icon',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { 'aria-hidden': 'true' },
  styles: `
    :host {
      display: inline-flex;
    }
    svg {
      width: 64px;
      height: 64px;
    }
  `,
  template: `
    <svg
      viewBox="0 0 48 48"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
    >
      @switch (category()) {
        @case ('HAIRCUT') {
          <circle cx="15" cy="37" r="5" />
          <circle cx="33" cy="37" r="5" />
          <path d="M18.5 33.5 38 6M29.5 33.5 10 6" />
        }
        @case ('BEARD') {
          <path d="M12 8v14a12 12 0 0 0 24 0V8" />
          <path d="M19 26q5 4 10 0" />
        }
        @case ('SHAVE') {
          <path d="M8 18h24l4 4H8z" />
          <path d="M32 22l8 14" />
          <path d="M12 18v-3h16v3" />
        }
        @case ('COLOUR') {
          <path d="M24 6c-6 9-11 15-11 21a11 11 0 0 0 22 0c0-6-5-12-11-21z" />
        }
        @case ('KIDS') {
          <circle cx="24" cy="15" r="7" />
          <path d="M17 13q7-5 14 0" />
          <path d="M11 42a13 13 0 0 1 26 0" />
        }
        @case ('PACKAGE') {
          <rect x="9" y="18" width="30" height="22" rx="2" />
          <path d="M7 18h34M24 18v22" />
          <path d="M24 18c-2-6-9-8-10-4s6 4 10 4c4 0 11 0 10-4s-8-2-10 4" />
        }
        @default {
          <rect x="8" y="12" width="32" height="8" rx="2" />
          <path d="M12 20v14M17 20v14M22 20v14M27 20v14M32 20v14M37 20v10" />
        }
      }
    </svg>
  `,
})
export class ServiceIcon {
  readonly category = input.required<ServiceCategory>();
}
