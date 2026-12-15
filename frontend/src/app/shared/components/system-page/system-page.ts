import { Component, input } from '@angular/core';
import { SectionHeading } from '../section-heading/section-heading';

export type SystemPageIcon = 'search' | 'alert' | 'wifi' | 'clock' | 'lock';
export type SystemPageTone = 'accent' | 'error' | 'warning';

/** Layout shared by the error and system pages (Figma "States / Errors and system pages"). */
@Component({
  selector: 'app-system-page',
  imports: [SectionHeading],
  templateUrl: './system-page.html',
  styleUrl: './system-page.css',
})
export class SystemPage {
  readonly icon = input.required<SystemPageIcon>();
  readonly tone = input<SystemPageTone>('accent');
  /** Big status number above the title (404, 500, 403), or null. */
  readonly code = input<string | null>(null);
  /** Already translated */
  readonly title = input.required<string>();
  /** Already translated */
  readonly message = input.required<string>();
}
