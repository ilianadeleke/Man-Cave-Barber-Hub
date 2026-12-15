import { Component, computed, input } from '@angular/core';
import { ActiveBarber } from '../../employees/services/employee-api-client';

@Component({
  selector: 'app-barber-card',
  templateUrl: './barber-card.html',
  styleUrl: './barber-card.css',
})
export class BarberCard {
  readonly barber = input.required<ActiveBarber>();

  protected readonly fullName = computed(
    () => `${this.barber().firstName} ${this.barber().lastName}`,
  );
  protected readonly initials = computed(() =>
    `${this.barber().firstName[0] ?? ''}${this.barber().lastName[0] ?? ''}`.toUpperCase(),
  );
}
