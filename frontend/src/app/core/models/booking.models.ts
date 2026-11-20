export type UserRole = 'TRAVELER' | 'OPERATOR' | 'ADMIN';

export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED';
export type ScheduleStatus = 'OPEN' | 'FULL' | 'RESCHEDULED' | 'CANCELLED' | 'COMPLETED';
export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED';

export type ActivityCategory =
  | 'ADVENTURE'
  | 'CULTURAL'
  | 'HERITAGE'
  | 'FOOD'
  | 'NATURE'
  | 'WELLNESS'
  | 'WATER_SPORTS'
  | 'CITY_TOUR'
  | 'SIGHTSEEING';

export type PaymentMode = 'UPI' | 'CARD' | 'NETBANKING';

/** ISO date `YYYY-MM-DD` */
export type IsoDate = string;
/** 24h time `HH:mm` or `HH:mm:ss` */
export type IsoTime = string;
/** ISO-8601 date-time */
export type IsoDateTime = string;

export interface User {
  userId: number;
  fullName: string;
  email: string;
  phone?: string;
  role: UserRole;
}

export interface AuthResponse {
  jwtToken: string;
  tokenType?: 'Bearer';
  expiresIn?: number;
  user: User;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  phone: string;
  password: string;
  role: Exclude<UserRole, 'ADMIN'>;
}

export interface Activity {
  activityId: number;
  operatorId: number;
  title: string;
  description: string;
  city: string;
  category: ActivityCategory;
  durationHours: number;
  basePriceInr: number;
  meetingPoint: string;
  approvalStatus: ApprovalStatus;
}

export interface ActivitySchedule {
  scheduleId: number;
  activityId: number;
  slotDate: IsoDate;
  startTime: IsoTime;
  maxCapacity: number;
  bookedSeats: number;
  effectivePriceInr: number;
  scheduleStatus: ScheduleStatus;
}

export interface Booking {
  bookingId: number;
  bookingRef: string;
  travelerId: number;
  scheduleId: number;
  activityTitle: string;
  slotDate: IsoDate;
  participantCount: number;
  totalAmountInr: number;
  bookingStatus: BookingStatus;
  specialNotes?: string | null;
}

export interface CreateBookingRequest {
  scheduleId: number;
  participantCount: number;
  specialNotes?: string;
}

export interface CoordinationMessage {
  messageId: number;
  bookingId: number;
  senderName: string;
  senderRole: UserRole;
  messageText: string;
  sentAt: IsoDateTime;
}

export interface ApiError {
  status: number;
  message: string;
  timestamp?: IsoDateTime;
  path?: string;
}
