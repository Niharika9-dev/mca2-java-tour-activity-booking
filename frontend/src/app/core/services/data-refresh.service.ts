import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, merge, timer } from 'rxjs';
import { map } from 'rxjs/operators';

/**
 * Tiny change bus for the live API services. Every successful write calls `notify()`,
 * and every read stream is built on `changes$`, so open screens re-fetch automatically —
 * the same "live observable" behaviour the in-memory mock store gave the components.
 */
@Injectable({ providedIn: 'root' })
export class DataRefreshService {
  private readonly bus$ = new BehaviorSubject<void>(undefined);

  /** Emits immediately, then after every write. */
  readonly changes$: Observable<void> = this.bus$.asObservable();

  notify(): void {
    this.bus$.next();
  }

  /** `changes$` plus a periodic tick, for data other users change (e.g. message threads). */
  changesOrEvery(ms: number): Observable<void> {
    return merge(this.bus$, timer(ms, ms)).pipe(map(() => undefined));
  }
}
