import { Component, computed, input } from '@angular/core';
import { ActiveBarber } from '../../employees/services/employee-api-client';
import { BarberAvatar } from '../../../shared/components/barber-avatar/barber-avatar';

@Component({
  selector: 'app-barber-card',
  imports: [BarberAvatar],
  templateUrl: './barber-card.html',
  styleUrl: './barber-card.css',
})
export class BarberCard {
  readonly barber = input.required<ActiveBarber>();

  protected readonly fullName = computed(
    () => `${this.barber().firstName} ${this.barber().lastName}`,
  );
}
