import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-barber-layout',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, TranslatePipe],
  templateUrl: './barber-layout.html',
  styleUrl: './barber-layout.css',
})
export class BarberLayout {
  readonly links = [{ label: 'barber.nav.availability', path: '/barber/availability' }];
}
