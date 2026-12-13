import { Component, input } from '@angular/core';

@Component({
  selector: 'app-section-heading',
  templateUrl: './section-heading.html',
  styleUrl: './section-heading.css',
})
export class SectionHeading {
  readonly title = input.required<string>();
  readonly subtitle = input<string | null>(null);
  readonly level = input<1 | 2>(1);
}
