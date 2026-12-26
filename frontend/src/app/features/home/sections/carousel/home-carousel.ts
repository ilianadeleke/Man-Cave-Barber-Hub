import {
  Component,
  DestroyRef,
  ElementRef,
  afterRenderEffect,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';

@Component({
  selector: 'app-home-carousel',
  styleUrl: './home-carousel.css',
  templateUrl: './home-carousel.html',
})
export class HomeCarousel {
  readonly label = input.required<string>();
  readonly previousLabel = input.required<string>();
  readonly nextLabel = input.required<string>();
  readonly count = input.required<number>();

  private readonly track = viewChild.required<ElementRef<HTMLElement>>('track');
  readonly canScrollPrev = signal(false);
  readonly canScrollNext = signal(false);

  constructor() {
    const destroyRef = inject(DestroyRef);
    let observer: ResizeObserver | null = null;
    afterRenderEffect(() => {
      this.count();
      if (!observer && typeof ResizeObserver !== 'undefined') {
        observer = new ResizeObserver(() => this.updateArrows());
        observer.observe(this.track().nativeElement);
      }
      this.updateArrows();
    });
    destroyRef.onDestroy(() => observer?.disconnect());
  }

  scroll(direction: -1 | 1): void {
    const track = this.track().nativeElement;
    track.scrollBy({ left: direction * track.clientWidth, behavior: 'smooth' });
  }

  updateArrows(): void {
    const track = this.track().nativeElement;
    this.canScrollPrev.set(track.scrollLeft > 1);
    this.canScrollNext.set(track.scrollLeft + track.clientWidth < track.scrollWidth - 1);
  }
}
