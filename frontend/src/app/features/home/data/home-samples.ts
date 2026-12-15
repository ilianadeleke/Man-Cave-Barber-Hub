// Sample data until the real barbers (CUST-02) and reviews (REVIEWS-01) are wired in.
export interface BarberPreview {
  barberId: string;
  firstName: string;
  lastName: string;
  profilePhotoUrl: string | null;
  specialtyKey: string;
  yearsOfExperience: number;
  tagKeys: string[];
}

export interface ReviewPreview {
  id: string;
  rating: number;
  quoteKey: string;
  author: string;
  serviceKey: string;
}

export const SAMPLE_BARBERS: readonly BarberPreview[] = [
  {
    barberId: 'sample-marco',
    firstName: 'Marco',
    lastName: 'R.',
    profilePhotoUrl: null,
    specialtyKey: 'home.samples.specialties.fades',
    yearsOfExperience: 8,
    tagKeys: ['home.samples.tags.skinFade', 'home.samples.tags.beard'],
  },
  {
    barberId: 'sample-karim',
    firstName: 'Karim',
    lastName: 'B.',
    profilePhotoUrl: null,
    specialtyKey: 'home.samples.specialties.scissors',
    yearsOfExperience: 6,
    tagKeys: ['home.samples.tags.scissors', 'home.samples.tags.curls'],
  },
  {
    barberId: 'sample-sam',
    firstName: 'Sam',
    lastName: 'L.',
    profilePhotoUrl: null,
    specialtyKey: 'home.samples.specialties.beard',
    yearsOfExperience: 10,
    tagKeys: ['home.samples.tags.beard', 'home.samples.tags.hotTowel'],
  },
];

export const SAMPLE_REVIEWS: readonly ReviewPreview[] = [
  {
    id: 'sample-1',
    rating: 5,
    quoteKey: 'home.samples.reviews.jordan',
    author: 'Jordan R.',
    serviceKey: 'home.samples.tags.skinFade',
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
