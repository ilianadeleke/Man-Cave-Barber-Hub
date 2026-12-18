import { Component, computed, input, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-barber-avatar',
  imports: [TranslatePipe],
  templateUrl: './barber-avatar.html',
  styleUrl: './barber-avatar.css',
})
export class BarberAvatar {
  readonly url = input<string | null>(null);
  readonly firstName = input.required<string>();
  readonly lastName = input.required<string>();
  protected readonly failedUrl = signal<string | null>(null);
  protected readonly name = computed(() => `${this.firstName()} ${this.lastName()}`);
  protected readonly initials = computed(() =>
    `${this.firstName().charAt(0)}${this.lastName().charAt(0)}`.toUpperCase(),
  );
}
