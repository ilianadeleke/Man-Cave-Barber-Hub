import { formatDate } from '@angular/common';
import { Pipe, PipeTransform, inject } from '@angular/core';
import { LanguageService } from '../../core/i18n/language.service';

@Pipe({ name: 'localDate', pure: false })
export class LocalDatePipe implements PipeTransform {
  private language = inject(LanguageService);

  transform(value: Date | string | number | null | undefined, format = 'medium'): string {
    if (value === null || value === undefined || value === '') return '';
    return formatDate(value, format, this.language.locale());
  }
}
