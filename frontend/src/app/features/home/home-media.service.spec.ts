import { TestBed } from '@angular/core/testing';
import { EMPTY_HOME_MEDIA, HomeMediaService } from './home-media.service';

describe('HomeMediaService', () => {
  let media: HomeMediaService;

  beforeEach(() => {
    media = TestBed.inject(HomeMediaService);
  });

  it('starts with no pictures, so every spot is a solid colour', () => {
    expect(media.media()).toEqual(EMPTY_HOME_MEDIA);
  });

  it('keeps the other pictures when one is set', () => {
    media.set({ hero: '/images/hero.jpg' });
    media.set({ visit: '/images/front.jpg' });

    expect(media.media()).toEqual({
      ...EMPTY_HOME_MEDIA,
      hero: '/images/hero.jpg',
      visit: '/images/front.jpg',
    });
  });

  it('turns a URL into a CSS background, or null for no picture', () => {
    expect(media.background(null)).toBeNull();
    expect(media.background('/images/my shop.jpg')).toBe('url("/images/my%20shop.jpg")');
  });
});
