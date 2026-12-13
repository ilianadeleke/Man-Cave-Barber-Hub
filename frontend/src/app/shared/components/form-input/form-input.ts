import {
  AfterContentInit,
  Component,
  DestroyRef,
  booleanAttribute,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ControlValueAccessor, NgControl, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { fieldError } from '../../../core/auth/form-errors';
import { AppValidators } from '../../../core/validation/app-validators';

/** Every field that takes typed characters. "textarea" gives a multi-line field. */
export type FormInputType =
  | 'text'
  | 'email'
  | 'password'
  | 'number'
  | 'tel'
  | 'url'
  | 'search'
  | 'date'
  | 'time'
  | 'datetime-local'
  | 'month'
  | 'textarea';

/** Types whose spaces before and after are removed when the user leaves the field. */
const TRIMMED_TYPES: ReadonlySet<FormInputType> = new Set([
  'text',
  'email',
  'tel',
  'url',
  'search',
  'textarea',
]);

let nextId = 0;

@Component({
  imports: [TranslatePipe],
  selector: 'app-form-input',
  styleUrl: './form-input.css',
  templateUrl: './form-input.html',
})
export class FormInput implements ControlValueAccessor, AfterContentInit {
  private readonly ngControl = inject(NgControl, { self: true, optional: true });
  private readonly destroyRef = inject(DestroyRef);

  readonly label = input.required<string>();
  readonly type = input<FormInputType>('text');

  /** id of the input; the error is `${inputId}-error` and the hint `${inputId}-hint`. */
  readonly inputId = input<string>(`app-form-input-${nextId++}`);
  readonly placeholder = input<string>('');
  readonly hint = input<string>('');
  readonly autocomplete = input<string | null>(null);
  readonly inputmode = input<string | null>(null);
  readonly min = input<string | number | null>(null);
  readonly max = input<string | number | null>(null);
  readonly step = input<string | number | null>(null);
  readonly maxlength = input<number | null>(null);
  readonly rows = input<number>(4);
  readonly readonly = input(false, { transform: booleanAttribute });
  readonly required = input<boolean | undefined>(undefined);
  readonly errorMessages = input<Record<string, string>>({});

  protected readonly value = signal('');
  protected readonly disabled = signal(false);

  /** Bumped on every value, status or touched change of the control, so the template follows it. */
  private readonly controlChanges = signal(0);

  protected readonly error = computed(() => {
    this.controlChanges();
    const control = this.ngControl?.control;
    return control ? fieldError(control, this.errorMessages()) : null;
  });

  protected readonly isRequired = computed(() => {
    this.controlChanges();
    const forced = this.required();
    if (forced !== undefined) return forced;
    const control = this.ngControl?.control;
    return (
      !!control &&
      (control.hasValidator(Validators.required) || control.hasValidator(AppValidators.notBlank))
    );
  });

  protected readonly errorId = computed(() => `${this.inputId()}-error`);
  protected readonly hintId = computed(() => `${this.inputId()}-hint`);
  protected readonly describedBy = computed(() => {
    const ids = [this.hint() ? this.hintId() : null, this.error() ? this.errorId() : null];
    return ids.filter(Boolean).join(' ') || null;
  });

  private onChange: (value: unknown) => void = () => {};
  private onTouched: () => void = () => {};

  constructor() {
    if (this.ngControl) {
      this.ngControl.valueAccessor = this;
    }
  }

  // formControlName connects its control after this component's ngOnInit, so listen here.
  ngAfterContentInit(): void {
    this.ngControl?.control?.events
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.controlChanges.update((n) => n + 1));
    this.controlChanges.update((n) => n + 1);
  }

  writeValue(value: unknown): void {
    this.value.set(value === null || value === undefined ? '' : String(value));
  }

  registerOnChange(fn: (value: unknown) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.disabled.set(isDisabled);
  }

  protected onInput(event: Event): void {
    const text = (event.target as HTMLInputElement | HTMLTextAreaElement).value;
    this.value.set(text);
    this.onChange(this.toModel(text));
  }

  protected onBlur(): void {
    const text = this.value();
    if (TRIMMED_TYPES.has(this.type()) && text !== text.trim()) {
      this.value.set(text.trim());
      this.onChange(text.trim());
    }
    this.onTouched();
  }

  /** A number field gives a number (or null when empty), like Angular's own number inputs. */
  private toModel(text: string): unknown {
    if (this.type() !== 'number') return text;
    if (text.trim() === '') return null;
    return Number(text);
  }
}
