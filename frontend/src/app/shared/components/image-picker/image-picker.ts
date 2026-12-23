import { Component, OnDestroy, computed, input, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

const MAX_IMAGE_BYTES = 2 * 1024 * 1024;
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

/** A reusable picker: undefined = keep, null = remove, File = upload/replace. */
@Component({
  selector: 'app-image-picker',
  imports: [TranslatePipe],
  templateUrl: './image-picker.html',
  styleUrl: './image-picker.css',
})
export class ImagePicker implements OnDestroy {
  readonly currentUrl = input<string | null>(null);
  readonly name = input('');
  readonly disabled = input(false);
  readonly inputId = input.required<string>();
  readonly selection = signal<File | null | undefined>(undefined);
  readonly error = signal('');
  readonly invalid = computed(() => !!this.error());
  private readonly objectUrl = signal<string | null>(null);

  readonly preview = computed(() =>
    this.selection() === undefined ? this.currentUrl() : this.objectUrl(),
  );
  readonly fileName = computed(() => this.selection()?.name);

  selectFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || this.disabled()) return;
    if (!ALLOWED_TYPES.includes(file.type)) {
      this.error.set('images.invalidType');
      return;
    }
    if (!file.size || file.size > MAX_IMAGE_BYTES) {
      this.error.set('images.invalidSize');
      return;
    }
    this.releasePreview();
    this.objectUrl.set(URL.createObjectURL(file));
    this.selection.set(file);
    this.error.set('');
  }

  remove(): void {
    this.releasePreview();
    this.selection.set(this.currentUrl() ? null : undefined);
    this.error.set('');
  }

  undo(): void {
    this.releasePreview();
    this.selection.set(undefined);
    this.error.set('');
  }

  ngOnDestroy(): void {
    this.releasePreview();
  }

  private releasePreview(): void {
    const url = this.objectUrl();
    if (url) URL.revokeObjectURL(url);
    this.objectUrl.set(null);
  }
}
