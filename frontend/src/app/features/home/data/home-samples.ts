// Sample reviews until REVIEWS-01 is done.
export interface ReviewPreview {
  id: string;
  rating: number;
  quoteKey: string;
  author: string;
  serviceKey: string;
}

export const SAMPLE_REVIEWS: readonly ReviewPreview[] = [
  {
    id: 'sample-1',
    rating: 5,
    quoteKey: 'home.samples.reviews.jordan',
    author: 'Jordan R.',
    serviceKey: 'home.samples.services.skinFade',
  },
  {
    id: 'sample-2',
    rating: 5,
    quoteKey: 'home.samples.reviews.alexis',
    author: 'Alexis M.',
    serviceKey: 'home.samples.services.haircutBeard',
  },
  {
    id: 'sample-3',
    rating: 5,
    quoteKey: 'home.samples.reviews.samuel',
    author: 'Samuel T.',
    serviceKey: 'home.samples.services.beardTrim',
  },
];
