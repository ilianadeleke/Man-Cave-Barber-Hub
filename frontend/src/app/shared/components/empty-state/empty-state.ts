import { Component, input } from '@angular/core';
import { Card } from '../card/card';

@Component({
  selector: 'app-empty-state',
  imports: [Card],
  templateUrl: './empty-state.html',
  styleUrl: './empty-state.css',
})
export class EmptyState {
  readonly title = input.required<string>();
  readonly message = input<string | null>(null);
}
