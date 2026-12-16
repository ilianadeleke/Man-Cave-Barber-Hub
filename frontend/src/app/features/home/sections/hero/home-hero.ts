import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { HomeMediaService } from '../../home-media.service';

@Component({
  imports: [RouterLink, TranslatePipe],
  selector: 'app-home-hero',
  styleUrls: ['../home-section.css', './home-hero.css'],
  templateUrl: './home-hero.html',
})
export class HomeHero {
  readonly bookLink = input<string | null>(null);
  readonly media = inject(HomeMediaService);
}
