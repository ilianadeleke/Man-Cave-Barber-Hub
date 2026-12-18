import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { ImagePicker } from './image-picker';

describe('ImagePicker', () => {
  let fixture: ComponentFixture<ImagePicker>;
  let picker: ImagePicker;
  const create = vi.fn(() => 'blob:preview');
  const revoke = vi.fn();

  beforeEach(async () => {
    vi.stubGlobal(
      'URL',
      class extends URL {
        static override createObjectURL = create;
        static override revokeObjectURL = revoke;
      },
    );
    await TestBed.configureTestingModule({
      imports: [ImagePicker],
      providers: [provideTranslateService()],
    }).compileComponents();
    fixture = TestBed.createComponent(ImagePicker);
    fixture.componentRef.setInput('inputId', 'test-photo');
    fixture.componentRef.setInput('currentUrl', 'https://example.com/old.png');
    fixture.detectChanges();
    picker = fixture.componentInstance;
  });

  afterEach(() => {
    fixture.destroy();
    vi.unstubAllGlobals();
    vi.clearAllMocks();
  });

  function choose(file: File): void {
    const control = fixture.nativeElement.querySelector('input') as HTMLInputElement;
    Object.defineProperty(control, 'files', { configurable: true, value: [file] });
    control.dispatchEvent(new Event('change'));
    fixture.detectChanges();
  }

  it.each(['image/jpeg', 'image/png', 'image/webp'])('previews an allowed %s file', (type) => {
    const file = new File(['bytes'], 'photo', { type });
    choose(file);
    expect(picker.selection()).toBe(file);
    expect(picker.preview()).toBe('blob:preview');
    expect(picker.invalid()).toBe(false);
    expect(create).toHaveBeenCalledWith(file);
  });

  it('rejects a wrong type, an empty file and a file over 2 MB', () => {
    choose(new File(['bytes'], 'document.pdf', { type: 'application/pdf' }));
    expect(picker.error()).toBe('images.invalidType');
    expect(picker.selection()).toBeUndefined();
    choose(new File([], 'empty.png', { type: 'image/png' }));
    expect(picker.error()).toBe('images.invalidSize');
    choose(new File([new Uint8Array(2 * 1024 * 1024 + 1)], 'large.png', { type: 'image/png' }));
    expect(picker.error()).toBe('images.invalidSize');
    expect(picker.preview()).toBe('https://example.com/old.png');
    picker.undo();
    expect(picker.invalid()).toBe(false);
  });

  it('revokes previews when replacing, removing or undoing', () => {
    choose(new File(['one'], 'one.png', { type: 'image/png' }));
    choose(new File(['two'], 'two.png', { type: 'image/png' }));
    expect(revoke).toHaveBeenCalledWith('blob:preview');
    picker.remove();
    expect(picker.selection()).toBeNull();
    expect(picker.preview()).toBeNull();
    picker.undo();
    expect(picker.selection()).toBeUndefined();
    expect(picker.preview()).toBe('https://example.com/old.png');
  });
});
