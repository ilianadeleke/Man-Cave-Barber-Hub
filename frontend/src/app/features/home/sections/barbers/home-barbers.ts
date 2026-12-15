import { Component, inject } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { SAMPLE_BARBERS } from '../../data/home-samples';
import { HomeMediaService } from '../../home-media.service';

@Component({
  imports: [TranslatePipe],
  selector: 'app-home-barbers',
  styleUrls: ['../home-section.css', './home-barbers.css'],
  templateUrl: './home-barbers.html',
})
export class HomeBarbers {
  readonly media = inject(HomeMediaService);
  readonly barbers = SAMPLE_BARBERS;

  initials(firstName: string, lastName: string): string {
    return `${firstName.charAt(0)}${lastName.charAt(0)}`.toUpperCase();
  }
}
