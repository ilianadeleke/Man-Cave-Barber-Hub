import { Component, computed, inject } from '@angular/core';
import { AuthorizationService } from '../../../core/auth/authorization.service';
import { HomeBarbers } from '../sections/barbers/home-barbers';
import { HomeHero } from '../sections/hero/home-hero';
import { HomeReviews } from '../sections/reviews/home-reviews';
import { HomeServices } from '../sections/services/home-services';
import { HomeVisit } from '../sections/visit/home-visit';

@Component({
  imports: [HomeHero, HomeServices, HomeBarbers, HomeReviews, HomeVisit],
  selector: 'app-home-page',
  styleUrl: './home-page.css',
  templateUrl: './home-page.html',
})
export class HomePage {
  private readonly authorization = inject(AuthorizationService);

  readonly bookLink = computed<string | null>(() => {
    const state = this.authorization.state();
    if (state.loading || !state.authenticated) return '/login';
    return this.authorization.allows('/customer/book') ? '/customer/book' : null;
  });
}
