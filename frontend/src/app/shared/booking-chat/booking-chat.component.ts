import { AfterViewChecked, Component, ElementRef, Input, OnChanges, ViewChild, inject } from '@angular/core';
import { AsyncPipe, DatePipe, NgClass, NgFor, NgIf } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { EMPTY, Observable } from 'rxjs';
import { tap } from 'rxjs/operators';
import { CoordinationMessage, UserRole } from '../../core/models/booking.models';
import { TourBookingService } from '../../core/services/tour-booking.service';

const MAX_MESSAGE = 500;

@Component({
  selector: 'app-booking-chat',
  standalone: true,
  imports: [NgIf, NgFor, NgClass, AsyncPipe, DatePipe, ReactiveFormsModule],
  template: `
    <div class="chat">
      <div class="chat__header">
        <strong>💬 {{ counterpartName }}</strong>
        <span class="text-xs text-muted">{{ replyHint }}</span>
      </div>

      <div #scroller class="chat__messages" aria-live="polite">
        <ng-container *ngIf="messages$ | async as messages">
          <p *ngIf="!messages.length" class="chat__empty text-sm text-muted">
            No messages yet. Ask about pickup, dietary needs or anything else.
          </p>
          <div *ngFor="let m of messages; trackBy: trackById" class="bubble"
               [ngClass]="m.senderRole === viewerRole ? 'bubble--mine' : 'bubble--theirs'">
            <span class="bubble__sender text-xs">{{ m.senderRole === viewerRole ? 'You' : m.senderName }}</span>
            <p class="bubble__text">{{ m.messageText }}</p>
            <time class="bubble__time text-xs" [attr.datetime]="m.sentAt">{{ m.sentAt | date: 'd MMM, h:mm a' }}</time>
          </div>
        </ng-container>
      </div>

      <form *ngIf="!readonly; else closed" class="chat__composer" [formGroup]="form" (ngSubmit)="send()">
        <textarea class="form-control" rows="1" formControlName="messageText" [attr.maxlength]="maxLength"
                  placeholder="Type a message…" aria-label="Message to operator"
                  (keydown.enter)="onEnter($any($event))"></textarea>
        <button type="submit" class="btn btn-accent" [disabled]="form.invalid || sending">Send</button>
      </form>
      <ng-template #closed>
        <p class="chat__closed text-xs text-muted">This conversation is closed because the booking is {{ closedReason }}.</p>
      </ng-template>
    </div>
  `,
  styles: [`
    .chat { border-top: 1px solid var(--color-border); margin-top: var(--space-4); padding-top: var(--space-4); }
    .chat__header { display: flex; flex-wrap: wrap; justify-content: space-between; gap: var(--space-2); margin-bottom: var(--space-3); color: var(--color-primary); }
    .chat__messages { display: flex; flex-direction: column; gap: var(--space-2); max-height: 280px; overflow-y: auto;
      padding: var(--space-3); background: var(--color-bg); border-radius: var(--radius-md); }
    .chat__empty { text-align: center; margin: var(--space-4) 0; }
    .bubble { max-width: 78%; padding: var(--space-2) var(--space-3); border-radius: var(--radius-md); box-shadow: var(--shadow-sm); }
    .bubble--mine { align-self: flex-end; background: var(--color-accent); color: #fff; border-bottom-right-radius: 2px; }
    .bubble--theirs { align-self: flex-start; background: var(--color-surface); border: 1px solid var(--color-border); border-bottom-left-radius: 2px; }
    .bubble__sender { display: block; font-weight: 600; opacity: .85; }
    .bubble__text { margin: 2px 0; white-space: pre-wrap; word-break: break-word; font-size: var(--fs-sm); }
    .bubble__time { display: block; text-align: right; opacity: .7; }
    .chat__composer { display: flex; gap: var(--space-2); margin-top: var(--space-3); align-items: flex-end; }
    .chat__composer textarea { resize: none; min-height: 40px; max-height: 120px; }
    .chat__closed { margin: var(--space-3) 0 0; text-align: center; }
  `]
})
export class BookingChatComponent implements OnChanges, AfterViewChecked {
  private readonly svc = inject(TourBookingService);
  private readonly fb = inject(FormBuilder);

  @Input({ required: true }) bookingId!: number;
  @Input() counterpartName = 'Tour Operator';
  @Input() viewerRole: UserRole = 'TRAVELER';
  @Input() replyHint = 'Typically replies within a few minutes';
  @Input() readonly = false;
  @Input() closedReason = 'closed';

  @ViewChild('scroller') private scroller?: ElementRef<HTMLDivElement>;

  readonly maxLength = MAX_MESSAGE;
  messages$: Observable<CoordinationMessage[]> = EMPTY;
  sending = false;
  private shouldScroll = false;

  readonly form = this.fb.nonNullable.group({
    messageText: ['', [Validators.required, Validators.maxLength(MAX_MESSAGE), Validators.pattern(/\S/)]]
  });

  ngOnChanges(): void {
    this.messages$ = this.svc.getMessages(this.bookingId).pipe(tap(() => (this.shouldScroll = true)));
  }

  ngAfterViewChecked(): void {
    if (this.shouldScroll && this.scroller) {
      const el = this.scroller.nativeElement;
      el.scrollTop = el.scrollHeight;
      this.shouldScroll = false;
    }
  }

  onEnter(event: KeyboardEvent): void {
    if (!event.shiftKey) {
      event.preventDefault();
      this.send();
    }
  }

  send(): void {
    if (this.form.invalid || this.sending) return;
    this.sending = true;
    this.svc.sendMessage(this.bookingId, this.form.getRawValue().messageText).subscribe({
      next: () => {
        this.form.reset();
        this.sending = false;
      },
      error: () => (this.sending = false)
    });
  }

  trackById(_: number, m: CoordinationMessage): number {
    return m.messageId;
  }
}
