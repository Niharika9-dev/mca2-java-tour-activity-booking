import { Component, inject } from '@angular/core';
import { AsyncPipe, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { combineLatest } from 'rxjs';
import { debounceTime, map, startWith } from 'rxjs/operators';
import { Activity, ActivityCategory } from '../../core/models/booking.models';
import { CATEGORY_META, TourBookingService } from '../../core/services/tour-booking.service';
import { InrPipe } from '../../shared/pipes/inr.pipe';

type CategoryFilter = ActivityCategory | 'ALL';

const PRICE_CEILING = 5000;
const FILTER_CATEGORIES: ActivityCategory[] = ['ADVENTURE', 'CULTURAL', 'HERITAGE', 'FOOD', 'SIGHTSEEING'];

@Component({
  selector: 'app-tour-catalog',
  standalone: true,
  imports: [NgIf, NgFor, AsyncPipe, ReactiveFormsModule, RouterLink, InrPipe],
  templateUrl: './tour-catalog.component.html',
  styleUrls: ['./tour-catalog.component.css']
})
export class TourCatalogComponent {
  private readonly svc = inject(TourBookingService);
  private readonly fb = inject(FormBuilder);

  readonly priceCeiling = PRICE_CEILING;
  readonly categoryMeta = CATEGORY_META;
  readonly categories: { value: CategoryFilter; label: string; icon: string }[] = [
    { value: 'ALL', label: 'All', icon: '✨' },
    ...FILTER_CATEGORIES.map(c => ({ value: c, ...CATEGORY_META[c] }))
  ];
  readonly cities$ = this.svc.getCities();

  readonly filters = this.fb.nonNullable.group({
    keyword: '',
    city: '',
    category: this.fb.nonNullable.control<CategoryFilter>('ALL'),
    maxPrice: PRICE_CEILING
  });

  readonly tours$ = combineLatest([
    this.svc.getApprovedActivities(),
    this.filters.valueChanges.pipe(
      startWith(null),
      debounceTime(150),
      map(() => this.filters.getRawValue())
    )
  ]).pipe(
    map(([activities, f]) => {
      const keyword = f.keyword.trim().toLowerCase();
      return activities.filter(a =>
        (!f.city || a.city === f.city) &&
        (f.category === 'ALL' || a.category === f.category) &&
        a.basePriceInr <= f.maxPrice &&
        (!keyword || [a.title, a.description, a.city, a.meetingPoint].some(t => t.toLowerCase().includes(keyword)))
      );
    })
  );

  get hasActiveFilters(): boolean {
    const f = this.filters.getRawValue();
    return !!f.keyword || !!f.city || f.category !== 'ALL' || f.maxPrice < PRICE_CEILING;
  }

  setCategory(category: CategoryFilter): void {
    this.filters.controls.category.setValue(category);
  }

  resetFilters(): void {
    this.filters.reset();
  }

  trackById(_: number, a: Activity): number {
    return a.activityId;
  }

  formatDuration(hours: number): string {
    const h = Math.floor(hours);
    const m = Math.round((hours - h) * 60);
    return m ? `${h}h ${m}m` : `${h} hr${h > 1 ? 's' : ''}`;
  }
}
