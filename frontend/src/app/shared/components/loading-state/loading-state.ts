import { Component, computed, input } from '@angular/core';
import { Card } from '../card/card';

@Component({
  selector: 'app-loading-state',
  imports: [Card],
  templateUrl: './loading-state.html',
  styleUrl: './loading-state.css',
})
export class LoadingState {
  /** Text for screen readers, already translated, e.g. 'common.loading' | translate */
  readonly label = input.required<string>();
  readonly count = input(3);

  protected readonly items = computed(() => Array.from({ length: this.count() }, (_, i) => i));
}
