import { formatCurrency, getCurrencySymbol } from '@angular/common';
import { Pipe, PipeTransform, inject } from '@angular/core';
import { LanguageService } from '../../core/i18n/language.service';

@Pipe({ name: 'localCurrency', pure: false })
export class LocalCurrencyPipe implements PipeTransform {
  private language = inject(LanguageService);

  transform(value: number | null | undefined, digitsInfo?: string): string {
    if (value === null || value === undefined) return '';
    const locale = this.language.locale();
    return formatCurrency(
      value,
      locale,
      getCurrencySymbol('CAD', 'narrow', locale),
      'CAD',
      digitsInfo,
    );
  }
}
