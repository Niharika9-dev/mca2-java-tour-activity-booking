import { Activity, ActivityCategory, Booking, CreateBookingRequest, PaymentMode } from './booking.models';

/* View models shared by the live API services, the mock services and the components. */

export interface OperatorProfile {
  operatorId: number;
  businessName: string;
  city: string;
  rating: number;
  reviewCount: number;
  operatingSince: number;
  languages: string[];
  verified: boolean;
}

export interface ItineraryStep {
  title: string;
  detail: string;
}

export interface TourDetail {
  activity: Activity;
  operator: OperatorProfile;
  itinerary: ItineraryStep[];
  inclusions: string[];
}

export interface CheckoutRequest extends CreateBookingRequest {
  paymentMode: PaymentMode;
}

export interface BookingView extends Booking {
  activityId: number;
  city: string;
  category: ActivityCategory;
  startTime: string;
  meetingPoint: string;
  operatorName: string;
}

export const CATEGORY_META: Record<ActivityCategory, { label: string; icon: string }> = {
  ADVENTURE: { label: 'Adventure', icon: '🧗' },
  CULTURAL: { label: 'Cultural', icon: '🪔' },
  HERITAGE: { label: 'Heritage', icon: '🏛️' },
  FOOD: { label: 'Food', icon: '🍛' },
  SIGHTSEEING: { label: 'Sightseeing', icon: '📸' },
  NATURE: { label: 'Nature', icon: '🌿' },
  WELLNESS: { label: 'Wellness', icon: '🧘' },
  WATER_SPORTS: { label: 'Water Sports', icon: '🌊' },
  CITY_TOUR: { label: 'City Tour', icon: '🏙️' }
};
