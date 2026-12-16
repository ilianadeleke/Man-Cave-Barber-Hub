import { Injectable, signal } from '@angular/core';

export interface HomeMedia {
  hero: string | null;
  barbers: string | null;
  visit: string | null;
  services: Readonly<Record<string, string>>;
}

export const EMPTY_HOME_MEDIA: HomeMedia = {
  hero: null,
  barbers: null,
  visit: null,
  services: {},
};

@Injectable({ providedIn: 'root' })
export class HomeMediaService {
  private readonly state = signal<HomeMedia>(EMPTY_HOME_MEDIA);

  readonly media = this.state.asReadonly();

  set(media: Partial<HomeMedia>): void {
    this.state.update((current) => ({ ...current, ...media }));
  }

  background(url: string | null): string | null {
    return url ? `url("${encodeURI(url)}")` : null;
  }
}
