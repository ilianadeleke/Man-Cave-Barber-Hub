import { Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { SAMPLE_REVIEWS } from '../../data/home-samples';

@Component({
  imports: [TranslatePipe],
  selector: 'app-home-reviews',
  styleUrls: ['../home-section.css', './home-reviews.css'],
  templateUrl: './home-reviews.html',
})
export class HomeReviews {
  readonly reviews = SAMPLE_REVIEWS;
  readonly stars = [1, 2, 3, 4, 5];
}
