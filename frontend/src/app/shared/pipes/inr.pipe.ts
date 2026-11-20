import { Pipe, PipeTransform } from '@angular/core';

const INR_FORMAT = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 0
});

/** `12500 | inr` → `₹12,500` (Indian lakh grouping: `₹1,25,000`). */
@Pipe({ name: 'inr', standalone: true })
export class InrPipe implements PipeTransform {
  transform(value: number | null | undefined): string {
    return value == null || isNaN(value) ? '—' : INR_FORMAT.format(value);
  }
}
