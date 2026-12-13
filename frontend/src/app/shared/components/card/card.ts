import { Component, input } from '@angular/core';

@Component({
  selector: 'app-card',
  templateUrl: './card.html',
  styleUrl: './card.css',
  host: { '[class]': "'pad-' + padding()" },
})
export class Card {
  /** none = for tables that touch the edges; md = 16px; lg = 24px (default) */
  readonly padding = input<'none' | 'md' | 'lg'>('lg');
}
