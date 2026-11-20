import { Activity, ActivityCategory, ActivitySchedule, ApprovalStatus, Booking, ScheduleStatus } from './booking.models';
import { OperatorProfile } from './tour-view.models';

/* Operator workspace / admin moderation DTOs (match the Spring Boot responses). */

export interface ActivityUpsertRequest {
  title: string;
  city: string;
  category: ActivityCategory;
  durationHours: number;
  basePriceInr: number;
  meetingPoint: string;
  description: string;
}

export interface ScheduleCreateRequest {
  slotDate: string;
  startTime: string;
  maxCapacity: number;
  effectivePriceInr: number;
}

export interface ScheduleUpdateRequest {
  maxCapacity: number;
  effectivePriceInr: number;
}

export interface ScheduleStatusRequest {
  scheduleStatus: ScheduleStatus;
  /** Required when `scheduleStatus === 'RESCHEDULED'`. */
  newSlotDate?: string;
  newStartTime?: string;
  /** Optional message broadcast to every active booking on the slot. */
  noteToTravelers?: string;
}

export interface ModerationNote {
  activityId: number;
  decision: ApprovalStatus;
  reason: string | null;
  decidedAt: string;
}

export interface OperatorTourRow {
  activity: Activity;
  upcomingSlots: number;
  seatsSold: number;
  moderationNote: ModerationNote | null;
}

export interface OperatorKpis {
  activeTours: number;
  pendingTours: number;
  upcomingSlots: number;
  confirmedTravelers: number;
  revenueInr: number;
}

export interface ManifestRow {
  booking: Booking;
  travelerName: string;
  travelerPhone: string;
  messageCount: number;
  lastMessageFromTraveler: boolean;
}

export interface SlotManifest {
  schedule: ActivitySchedule;
  activity: Activity;
  rows: ManifestRow[];
  cancelledCount: number;
  headcount: number;
  collectedInr: number;
}

export interface ModerationItem {
  activity: Activity;
  operator: OperatorProfile | null;
  note: ModerationNote | null;
}
