import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, combineLatest, of, timer } from 'rxjs';
import { delay, map } from 'rxjs/operators';
import {
  Activity,
  ActivityCategory,
  ActivitySchedule,
  ApiError,
  Booking,
  CoordinationMessage,
  CreateBookingRequest,
  PaymentMode
} from '../models/booking.models';
import { AuthService } from './auth.service';
import { isWeekend, isoDateOffset, todayIso } from '../utils/date.utils';
import { BookingView, CATEGORY_META, CheckoutRequest, OperatorProfile, TourDetail } from '../models/tour-view.models';
import type { TourBookingService } from './tour-booking.service';

/* ───────────────────────── Mock seed data ───────────────────────── */

export interface TravelerContact {
  userId: number;
  fullName: string;
  phone: string;
}

/** Mock traveler directory (real backend joins `users` on `booking.traveler_id`). */
export const TRAVELER_DIRECTORY: TravelerContact[] = [
  { userId: 101, fullName: 'Aarav Sharma', phone: '+91 98765 43210' },
  { userId: 301, fullName: 'Priya Nair', phone: '+91 98450 12345' },
  { userId: 302, fullName: 'Rohan Mehta', phone: '+91 98200 45678' },
  { userId: 303, fullName: 'Ananya Iyer', phone: '+91 99400 23456' },
  { userId: 304, fullName: 'Vikram Singh Rathore', phone: '+91 94140 34567' },
  { userId: 305, fullName: 'Sneha Kulkarni', phone: '+91 98220 56789' },
  { userId: 306, fullName: 'Arjun Reddy', phone: '+91 98490 67890' },
  { userId: 307, fullName: 'Fatima Sheikh', phone: '+91 98670 78901' },
  { userId: 308, fullName: 'Karan Malhotra', phone: '+91 98110 89012' },
  { userId: 309, fullName: 'Meera Banerjee', phone: '+91 98300 90123' },
  { userId: 310, fullName: 'Siddharth Joshi', phone: '+91 97690 11223' },
  { userId: 311, fullName: 'Divya Menon', phone: '+91 94470 22334' },
  { userId: 312, fullName: 'Harpreet Kaur', phone: '+91 98140 33445' }
];

const FILLER_NOTES: (string | null)[] = [
  null, null, null,
  'Vegetarian meals please.',
  'Travelling with a 6-year-old.',
  'First-timer — a little nervous!',
  'Celebrating a birthday 🎂',
  'Jain food — no root vegetables.',
  'One senior citizen in the group.',
  null
];

export const OPERATORS: OperatorProfile[] = [
  { operatorId: 201, businessName: 'Ganga Trails Adventures', city: 'Rishikesh', rating: 4.8, reviewCount: 1264, operatingSince: 2014, languages: ['Hindi', 'English'], verified: true },
  { operatorId: 202, businessName: 'Pink City Heritage Walks', city: 'Jaipur', rating: 4.7, reviewCount: 892, operatingSince: 2016, languages: ['Hindi', 'English', 'French'], verified: true },
  { operatorId: 203, businessName: 'Konkan Coast Experiences', city: 'Goa', rating: 4.6, reviewCount: 1530, operatingSince: 2012, languages: ['Konkani', 'English', 'Hindi'], verified: true },
  { operatorId: 204, businessName: 'Kashi Darshan Tours', city: 'Varanasi', rating: 4.9, reviewCount: 711, operatingSince: 2017, languages: ['Hindi', 'English', 'Bengali'], verified: true },
  { operatorId: 205, businessName: 'Taj Heritage Guides', city: 'Agra', rating: 4.7, reviewCount: 2048, operatingSince: 2010, languages: ['Hindi', 'English', 'Spanish'], verified: true }
];

interface ActivitySeed {
  activity: Activity;
  slotTimes: string[];
  capacity: number;
  itinerary: [string, string][];
  inclusions: string[];
}

const SEED: ActivitySeed[] = [
  {
    activity: { activityId: 1001, operatorId: 201, title: 'White Water Rafting: Shivpuri to Rishikesh', description: 'Tackle 16 km of Grade III rapids on the Ganga — including Roller Coaster and Golf Course — with certified river guides, ending with a cliff-jump stop and a riverside chai.', city: 'Rishikesh', category: 'ADVENTURE', durationHours: 3, basePriceInr: 1800, meetingPoint: 'Shivpuri Rafting Base Camp, NH-7, Rishikesh', approvalStatus: 'APPROVED' },
    slotTimes: ['08:00', '13:00'], capacity: 16,
    itinerary: [['Check-in & safety briefing', 'Meet the river guides, sign waivers and get fitted with helmets, life jackets and paddles.'], ['Paddle training on calm water', 'Learn commands, rescue drills and paddling technique before the first rapid.'], ['Shoot the rapids', 'Roller Coaster, Golf Course, Club House and Return to Sender — 16 km of white water.'], ['Cliff jump & chai stop', 'Optional cliff jump at a calm stretch, then ginger chai on the sand before the final leg to Laxman Jhula.']],
    inclusions: ['Certified guide & kayak support', 'All safety gear', 'Return transfer to Tapovan', 'Masala chai & snacks']
  },
  {
    activity: { activityId: 1002, operatorId: 201, title: 'Sunrise Yoga & Triveni Ghat Ganga Aarti', description: 'Begin with a gentle Hatha yoga session overlooking the Ganga, then join the evening Maha Aarti at Triveni Ghat with a local guide explaining the rituals.', city: 'Rishikesh', category: 'CULTURAL', durationHours: 2.5, basePriceInr: 899, meetingPoint: 'Parmarth Niketan Main Gate, Swarg Ashram', approvalStatus: 'APPROVED' },
    slotTimes: ['06:00', '17:30'], capacity: 20,
    itinerary: [['Welcome & intention setting', 'Introductions with your yoga acharya by the river.'], ['Hatha yoga & pranayama', '60 minutes of beginner-friendly asanas and breathwork.'], ['Walk to Triveni Ghat', 'Short walk through the ashram lanes with stories of Rishikesh.'], ['Ganga Aarti', 'Reserved spot for the aarti and a diya offering on the river.']],
    inclusions: ['Yoga mat', 'Diya & flowers for offering', 'Herbal tea']
  },
  {
    activity: { activityId: 1003, operatorId: 201, title: 'Kunjapuri Temple Sunrise Trek', description: 'A pre-dawn drive and short trek to Kunjapuri Devi temple for a sweeping Himalayan sunrise over Bandarpunch and Chaukhamba peaks.', city: 'Rishikesh', category: 'ADVENTURE', durationHours: 5, basePriceInr: 1299, meetingPoint: 'Tapovan Chowk, near Laxman Jhula Road', approvalStatus: 'APPROVED' },
    slotTimes: ['04:30'], capacity: 12,
    itinerary: [['Pickup from Tapovan', 'Drive 25 km uphill in a shared jeep.'], ['Trek to the summit', 'Climb ~300 steps to the temple at 1,676 m.'], ['Himalayan sunrise', 'Panoramic sunrise over the Garhwal Himalaya.'], ['Breakfast & return', 'Aloo paratha breakfast at a hillside dhaba before the drive back.']],
    inclusions: ['Jeep transfers', 'Trek leader', 'Breakfast']
  },
  {
    activity: { activityId: 1004, operatorId: 202, title: 'Amber Fort & Nahargarh Heritage Walk', description: 'Explore the Rajput grandeur of Amber Fort — Sheesh Mahal, Ganesh Pol and the zenana — then walk the ramparts to Jaigarh for views over the Aravallis.', city: 'Jaipur', category: 'HERITAGE', durationHours: 4, basePriceInr: 1499, meetingPoint: 'Suraj Pol Entrance, Amber Fort, Jaipur', approvalStatus: 'APPROVED' },
    slotTimes: ['08:30', '14:30'], capacity: 15,
    itinerary: [['Meet at Suraj Pol', 'Your licensed guide introduces the Kachwaha dynasty.'], ['Amber Fort palaces', 'Diwan-i-Aam, Sheesh Mahal and the Ganesh Pol gateway.'], ['Rampart walk', 'Walk the old fortification path toward Jaigarh.'], ['Rajasthani chai break', 'Kulhad chai overlooking Maota Lake.']],
    inclusions: ['Licensed heritage guide', 'Monument entry tickets', 'Kulhad chai']
  },
  {
    activity: { activityId: 1005, operatorId: 202, title: 'Old Jaipur Street Food Trail', description: 'Taste your way through the Pink City bazaars — pyaaz kachori at Rawat, lassi at Lassiwala, ghewar and Rajasthani kadhi — with a food historian.', city: 'Jaipur', category: 'FOOD', durationHours: 3, basePriceInr: 1199, meetingPoint: 'Badi Chaupar, opposite Hawa Mahal Road', approvalStatus: 'APPROVED' },
    slotTimes: ['17:00'], capacity: 12,
    itinerary: [['Hawa Mahal photo stop', 'Begin at the Palace of Winds at golden hour.'], ['Johari Bazaar tastings', 'Kachori, mirchi vada and dal pakwan.'], ['Sweets & lassi', 'Ghewar, mawa kachori and a clay-pot lassi.'], ['Dinner thali', 'End with a mini Rajasthani thali.']],
    inclusions: ['8+ tastings', 'Bottled water', 'Food historian host']
  },
  {
    activity: { activityId: 1006, operatorId: 203, title: 'Mandovi Sunset Cruise & Konkani Dinner', description: 'Sail the Mandovi river at sunset with live Goan folk music and dekhni dance, followed by a Konkani fish-curry-rice dinner at a riverside shack.', city: 'Goa', category: 'SIGHTSEEING', durationHours: 3, basePriceInr: 2499, meetingPoint: 'Santa Monica Jetty, Panaji', approvalStatus: 'APPROVED' },
    slotTimes: ['17:30'], capacity: 30,
    itinerary: [['Board at Panaji jetty', 'Welcome drink and seating on the upper deck.'], ['Sunset sail', 'Cruise past Reis Magos fort toward the Aguada lighthouse.'], ['Live folk performance', 'Fugdi and dekhni dances with a live band.'], ['Konkani dinner', 'Xitt kodi (fish curry rice) or veg thali at a riverside shack.']],
    inclusions: ['Cruise ticket', 'Welcome drink', 'Dinner (veg / non-veg)']
  },
  {
    activity: { activityId: 1007, operatorId: 203, title: 'Fontainhas Latin Quarter Walk & Feni Tasting', description: 'Wander the pastel lanes of Fontainhas, Goa’s Portuguese-era quarter, hear stories of its azulejo tiles and chapels, and finish with a guided cashew feni tasting.', city: 'Goa', category: 'CULTURAL', durationHours: 2.5, basePriceInr: 1399, meetingPoint: 'Our Lady of the Immaculate Conception Church steps, Panaji', approvalStatus: 'APPROVED' },
    slotTimes: ['09:00', '16:00'], capacity: 14,
    itinerary: [['Church Square', 'Start at the iconic white church in Panaji.'], ['Fontainhas lanes', 'Heritage homes, azulejo tiles and the São Sebastião chapel.'], ['Artisan stop', 'Visit a family-run tile-painting studio.'], ['Feni tasting', 'Taste cashew and coconut feni with Goan snacks (19+ only).']],
    inclusions: ['Local storyteller guide', 'Feni tasting flight', 'Goan snacks']
  },
  {
    activity: { activityId: 1008, operatorId: 203, title: 'Grande Island Snorkelling & Dolphin Trip', description: 'Speedboat out to Grande Island for snorkelling over coral reefs, dolphin spotting on the way, and a beach BBQ lunch.', city: 'Goa', category: 'ADVENTURE', durationHours: 6, basePriceInr: 3299, meetingPoint: 'Sinquerim Jetty, near Fort Aguada, Candolim', approvalStatus: 'APPROVED' },
    slotTimes: ['08:00'], capacity: 24,
    itinerary: [['Boat departure', 'Safety briefing and speedboat ride along the coast.'], ['Dolphin spotting', 'Look out for humpback dolphins near Bat Island.'], ['Snorkelling', 'Guided snorkelling at Grande Island reefs.'], ['Beach BBQ lunch', 'Grilled fish / paneer, rice and salads on the beach.']],
    inclusions: ['Snorkel gear', 'Life jackets', 'BBQ lunch', 'Lifeguard']
  },
  {
    activity: { activityId: 1009, operatorId: 205, title: 'Taj Mahal Sunrise Guided Tour', description: 'Beat the crowds and watch the marble of the Taj Mahal turn from rose to gold at sunrise, with a historian guide covering Mughal architecture and the Mehtab Bagh view.', city: 'Agra', category: 'HERITAGE', durationHours: 3, basePriceInr: 2199, meetingPoint: 'Taj Mahal East Gate Ticket Counter, Agra', approvalStatus: 'APPROVED' },
    slotTimes: ['05:45'], capacity: 18,
    itinerary: [['East Gate entry', 'Skip-the-line entry with pre-booked tickets.'], ['Sunrise at the Taj', 'Golden-hour photos from the Diana bench and the riverside terrace.'], ['Mausoleum & mosque', 'Pietra dura inlay, calligraphy and the guest house mosque.'], ['Breakfast', 'Bedai-jalebi breakfast at a local favourite.']],
    inclusions: ['ASI entry ticket', 'Historian guide', 'Shoe covers & water', 'Breakfast']
  },
  {
    activity: { activityId: 1010, operatorId: 205, title: 'Mughlai Food Walk in Kinari Bazaar', description: 'Dive into Agra’s old city for petha, bedai, Mughlai kebabs and the famous Agra chaat with a local foodie host.', city: 'Agra', category: 'FOOD', durationHours: 2.5, basePriceInr: 999, meetingPoint: 'Jama Masjid Main Steps, Kinari Bazaar, Agra', approvalStatus: 'APPROVED' },
    slotTimes: ['18:00'], capacity: 10,
    itinerary: [['Jama Masjid', 'Brief history of the 1648 mosque.'], ['Chaat corner', 'Aloo tikki, dahi bhalla and golgappe.'], ['Kebab lane', 'Seekh and shami kebabs off the coals.'], ['Petha finale', 'Taste five varieties of Agra petha.']],
    inclusions: ['10 tastings', 'Host', 'Bottled water']
  },
  {
    activity: { activityId: 1011, operatorId: 204, title: 'Dawn Boat Ride on the Ganges', description: 'Glide past 84 ghats at first light in a traditional wooden boat — witness morning rituals, Manikarnika Ghat and the city waking up along the river.', city: 'Varanasi', category: 'SIGHTSEEING', durationHours: 2, basePriceInr: 799, meetingPoint: 'Dashashwamedh Ghat, near the Aarti Platform', approvalStatus: 'APPROVED' },
    slotTimes: ['05:30', '17:45'], capacity: 10,
    itinerary: [['Board at Dashashwamedh', 'Meet your boatman and guide.'], ['Ghats at sunrise', 'Assi to Manikarnika — stories of each ghat.'], ['Diya offering', 'Float a leaf-boat diya on the river.'], ['Return & chai', 'Kulhad chai on the ghat steps.']],
    inclusions: ['Private-style rowing boat', 'Guide', 'Diya', 'Chai']
  },
  {
    activity: { activityId: 1012, operatorId: 204, title: 'Ancient Lanes & Kashi Vishwanath Corridor Walk', description: 'Navigate the labyrinthine galis of Kashi — silk weavers, hidden shrines, kachori-sabzi breakfasts — ending at the new Kashi Vishwanath Corridor.', city: 'Varanasi', category: 'CULTURAL', durationHours: 3, basePriceInr: 1099, meetingPoint: 'Godowlia Chowk, near the Police Booth', approvalStatus: 'APPROVED' },
    slotTimes: ['07:30'], capacity: 12,
    itinerary: [['Godowlia Chowk', 'Meet your Banarasi guide.'], ['Silk weavers', 'Watch a Banarasi saree being woven on a handloom.'], ['Kachori breakfast', 'Kachori-sabzi and jalebi at a century-old shop.'], ['Vishwanath Corridor', 'Walk the corridor from the ghat to the temple precinct.']],
    inclusions: ['Guide', 'Breakfast', 'Weaver visit']
  },
  {
    activity: { activityId: 1013, operatorId: 203, title: 'Dudhsagar Waterfall Jeep Safari', description: 'Ride a 4x4 through Bhagwan Mahavir Wildlife Sanctuary to the four-tiered Dudhsagar Falls, with a swim in the plunge pool (season permitting) and a spice-plantation lunch on the way back.', city: 'Goa', category: 'ADVENTURE', durationHours: 7, basePriceInr: 2799, meetingPoint: 'Collem Railway Station Forecourt, South Goa', approvalStatus: 'PENDING' },
    slotTimes: ['08:00'], capacity: 20,
    itinerary: [['Collem pickup', 'Board forest-department-registered 4x4 jeeps.'], ['Jungle drive', 'Cross streams and forest trails inside the sanctuary.'], ['Dudhsagar Falls', 'Time at the falls and plunge pool.'], ['Spice plantation lunch', 'Goan buffet lunch at a spice farm.']],
    inclusions: ['4x4 jeep', 'Forest entry fee', 'Life jacket', 'Lunch']
  },
  {
    activity: { activityId: 1014, operatorId: 201, title: 'Bungee Jumping at Mohan Chatti', description: 'Leap from an 83 m cantilever platform above the Hiul river gorge — India’s highest fixed-platform bungee — supervised by New Zealand-trained jump masters.', city: 'Rishikesh', category: 'ADVENTURE', durationHours: 3, basePriceInr: 3700, meetingPoint: 'Ganga Trails Office, Tapovan, Rishikesh', approvalStatus: 'PENDING' },
    slotTimes: ['09:00', '12:00'], capacity: 12,
    itinerary: [['Transfer to Mohan Chatti', '25 km drive from Tapovan.'], ['Weigh-in & briefing', 'Medical declaration, weight check and harness fitting.'], ['The jump', '83 m free fall above the river gorge.'], ['Certificate & video', 'Jump certificate; video available on request.']],
    inclusions: ['Return transfer', 'Jump certificate', 'Safety gear']
  },
  {
    activity: { activityId: 1015, operatorId: 202, title: 'Hot Air Balloon Ride over Amber Valley', description: 'Float over the Aravalli hills, Amber Fort and rural Rajasthan villages at sunrise, followed by a celebratory breakfast on landing.', city: 'Jaipur', category: 'SIGHTSEEING', durationHours: 3.5, basePriceInr: 14500, meetingPoint: 'Pink City Heritage Walks Desk, Amer Road, Jaipur', approvalStatus: 'PENDING' },
    slotTimes: ['06:00'], capacity: 8,
    itinerary: [['Hotel pickup', 'Early-morning pickup from central Jaipur hotels.'], ['Inflation & launch', 'Watch the balloon inflate at the launch site.'], ['Flight', 'Approx. 60 minutes over the Amber valley.'], ['Landing breakfast', 'Rajasthani breakfast where we land.']],
    inclusions: ['Hotel transfers', 'DGCA-licensed pilot', 'Breakfast', 'Flight certificate']
  },
  {
    activity: { activityId: 1016, operatorId: 204, title: 'Night Photography Walk on the Ghats', description: 'Photograph Varanasi after dark.', city: 'Varanasi', category: 'SIGHTSEEING', durationHours: 2, basePriceInr: 650, meetingPoint: 'Assi Ghat', approvalStatus: 'REJECTED' },
    slotTimes: ['20:00'], capacity: 10,
    itinerary: [],
    inclusions: []
  }
];

const DAYS_AHEAD = 14;
const MOCK_LATENCY_MS = 300;

/* ───────────────────────── Service ───────────────────────── */

@Injectable()
export class MockTourBookingService implements Pick<TourBookingService, keyof TourBookingService> {
  /** Kept for the real backend — see the `// HTTP:` comments on each method. */
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  private readonly activities$ = new BehaviorSubject<Activity[]>(SEED.map(s => s.activity));
  private readonly schedules$ = new BehaviorSubject<ActivitySchedule[]>([]);
  private readonly bookings$ = new BehaviorSubject<Booking[]>([]);
  private readonly messages$ = new BehaviorSubject<CoordinationMessage[]>([]);

  constructor() {
    this.seedSchedulesAndBookings();
  }

  /* ── Catalog ── */

  getApprovedActivities(): Observable<Activity[]> {
    // HTTP: return this.http.get<Activity[]>('/api/v1/activities', { params: { status: 'APPROVED' } });
    return this.activities$.pipe(
      map(list => list.filter(a => a.approvalStatus === 'APPROVED')),
      delay(MOCK_LATENCY_MS)
    );
  }

  getCities(): Observable<string[]> {
    // HTTP: return this.http.get<string[]>('/api/v1/activities/cities');
    return this.activities$.pipe(
      map(list => [...new Set(list.filter(a => a.approvalStatus === 'APPROVED').map(a => a.city))].sort())
    );
  }

  getTourDetail(activityId: number): Observable<TourDetail | null> {
    // HTTP: return this.http.get<TourDetail>(`/api/v1/activities/${activityId}`);
    return this.activities$.pipe(
      map(list => {
        const activity = list.find(a => a.activityId === activityId && a.approvalStatus === 'APPROVED');
        const seed = SEED.find(s => s.activity.activityId === activityId);
        const operator = OPERATORS.find(o => o.operatorId === activity?.operatorId);
        return activity && operator
          ? {
              activity,
              operator,
              itinerary: (seed?.itinerary ?? []).map(([title, detail]) => ({ title, detail })),
              inclusions: seed?.inclusions ?? []
            }
          : null;
      }),
      delay(MOCK_LATENCY_MS)
    );
  }

  getSchedules(activityId: number): Observable<ActivitySchedule[]> {
    // HTTP: return this.http.get<ActivitySchedule[]>(`/api/v1/activities/${activityId}/schedules`, { params: { from: todayIso() } });
    const today = todayIso();
    return this.schedules$.pipe(
      map(list =>
        list
          .filter(s => s.activityId === activityId && s.slotDate > today && (s.scheduleStatus === 'OPEN' || s.scheduleStatus === 'FULL'))
          .sort((a, b) => (a.slotDate + a.startTime).localeCompare(b.slotDate + b.startTime))
      )
    );
  }

  /* ── Bookings ── */

  createBooking(req: CheckoutRequest): Observable<Booking> {
    // HTTP: return this.http.post<Booking>('/api/v1/bookings', req);
    return timer(900).pipe(map(() => this.commitBooking(req)));
  }

  getMyBookings(): Observable<BookingView[]> {
    // HTTP: return this.http.get<Booking[]>('/api/v1/bookings/me');
    return combineLatest([this.bookings$, this.schedules$, this.activities$, this.auth.currentUser$]).pipe(
      map(([bookings, schedules, activities, user]) =>
        bookings
          .filter(b => b.travelerId === user?.userId)
          .map(b => {
            const schedule = schedules.find(s => s.scheduleId === b.scheduleId);
            const activity = activities.find(a => a.activityId === schedule?.activityId);
            const operator = OPERATORS.find(o => o.operatorId === activity?.operatorId);
            return {
              ...b,
              activityId: activity?.activityId ?? 0,
              city: activity?.city ?? '',
              category: activity?.category ?? 'SIGHTSEEING',
              startTime: schedule?.startTime ?? '',
              meetingPoint: activity?.meetingPoint ?? '',
              operatorName: operator?.businessName ?? 'Tour Operator'
            } as BookingView;
          })
      ),
      delay(MOCK_LATENCY_MS)
    );
  }

  cancelBooking(bookingId: number): Observable<Booking> {
    // HTTP: return this.http.patch<Booking>(`/api/v1/bookings/${bookingId}/cancel`, {});
    return timer(600).pipe(map(() => this.commitCancellation(bookingId)));
  }

  /* ── Coordination messages ── */

  getMessages(bookingId: number): Observable<CoordinationMessage[]> {
    // HTTP: return this.http.get<CoordinationMessage[]>(`/api/v1/bookings/${bookingId}/messages`);
    return this.messages$.pipe(
      map(list => list.filter(m => m.bookingId === bookingId).sort((a, b) => a.sentAt.localeCompare(b.sentAt)))
    );
  }

  sendMessage(bookingId: number, messageText: string): Observable<CoordinationMessage> {
    // HTTP: return this.http.post<CoordinationMessage>(`/api/v1/bookings/${bookingId}/messages`, { messageText });
    const user = this.auth.currentUser;
    const senderRole = user?.role ?? 'TRAVELER';
    const msg: CoordinationMessage = {
      messageId: this.nextId(this.messages$.value.map(m => m.messageId)),
      bookingId,
      senderName: user?.fullName ?? 'Traveler',
      senderRole,
      messageText: messageText.trim(),
      sentAt: new Date().toISOString()
    };
    this.messages$.next([...this.messages$.value, msg]);
    if (senderRole === 'TRAVELER') {
      this.queueOperatorReply(bookingId);
    }
    return of(msg).pipe(delay(150));
  }

  /**
   * MOCK ONLY — shared in-memory tables so `OperatorAdminService` mutates the same
   * data the traveler screens read. Remove once both services call the real API.
   */
  get store() {
    return {
      activities$: this.activities$,
      schedules$: this.schedules$,
      bookings$: this.bookings$,
      messages$: this.messages$
    };
  }

  /* ───────────────────────── Mock internals ───────────────────────── */

  private commitBooking(req: CheckoutRequest): Booking {
    const user = this.auth.currentUser;
    if (!user || user.role !== 'TRAVELER') {
      throw this.apiError(403, 'Please sign in as a traveler to book.');
    }
    const schedule = this.schedules$.value.find(s => s.scheduleId === req.scheduleId);
    if (!schedule || schedule.scheduleStatus !== 'OPEN') {
      throw this.apiError(409, 'This slot is no longer available. Please pick another time.');
    }
    const remaining = schedule.maxCapacity - schedule.bookedSeats;
    if (!Number.isInteger(req.participantCount) || req.participantCount < 1 || req.participantCount > remaining) {
      throw this.apiError(409, `Only ${remaining} seat(s) left for this slot.`);
    }
    const activity = this.activities$.value.find(a => a.activityId === schedule.activityId)!;

    const booking: Booking = {
      bookingId: this.nextId(this.bookings$.value.map(b => b.bookingId)),
      bookingRef: this.generateRef(),
      travelerId: user.userId,
      scheduleId: schedule.scheduleId,
      activityTitle: activity.title,
      slotDate: schedule.slotDate,
      participantCount: req.participantCount,
      totalAmountInr: schedule.effectivePriceInr * req.participantCount,
      bookingStatus: 'CONFIRMED',
      specialNotes: req.specialNotes?.trim() || null
    };

    this.adjustSeats(schedule.scheduleId, req.participantCount);
    this.bookings$.next([booking, ...this.bookings$.value]);
    return booking;
  }

  private commitCancellation(bookingId: number): Booking {
    const booking = this.bookings$.value.find(b => b.bookingId === bookingId);
    if (!booking || booking.travelerId !== this.auth.currentUser?.userId) {
      throw this.apiError(404, 'Booking not found.');
    }
    if (booking.bookingStatus !== 'CONFIRMED' && booking.bookingStatus !== 'PENDING') {
      throw this.apiError(409, `A ${booking.bookingStatus.toLowerCase()} booking cannot be cancelled.`);
    }
    const updated: Booking = { ...booking, bookingStatus: 'CANCELLED' };
    this.bookings$.next(this.bookings$.value.map(b => (b.bookingId === bookingId ? updated : b)));
    this.adjustSeats(booking.scheduleId, -booking.participantCount);
    return updated;
  }

  private adjustSeats(scheduleId: number, delta: number): void {
    this.schedules$.next(
      this.schedules$.value.map(s => {
        if (s.scheduleId !== scheduleId) return s;
        const bookedSeats = Math.min(s.maxCapacity, Math.max(0, s.bookedSeats + delta));
        const scheduleStatus =
          s.scheduleStatus === 'OPEN' || s.scheduleStatus === 'FULL'
            ? bookedSeats >= s.maxCapacity ? 'FULL' : 'OPEN'
            : s.scheduleStatus;
        return { ...s, bookedSeats, scheduleStatus };
      })
    );
  }

  private queueOperatorReply(bookingId: number): void {
    const booking = this.bookings$.value.find(b => b.bookingId === bookingId);
    const schedule = this.schedules$.value.find(s => s.scheduleId === booking?.scheduleId);
    const activity = this.activities$.value.find(a => a.activityId === schedule?.activityId);
    const operator = OPERATORS.find(o => o.operatorId === activity?.operatorId);
    const replies = [
      'Thanks for reaching out! Noted — our team will take care of it. 🙏',
      `Sure! Please reach the meeting point 15 minutes early: ${activity?.meetingPoint ?? 'see booking details'}.`,
      'Received. We will share the guide’s WhatsApp number one day before the tour.',
      'No problem at all — we have updated your booking notes.'
    ];
    timer(1500).subscribe(() => {
      const reply: CoordinationMessage = {
        messageId: this.nextId(this.messages$.value.map(m => m.messageId)),
        bookingId,
        senderName: operator?.businessName ?? 'Tour Operator',
        senderRole: 'OPERATOR',
        messageText: replies[Math.floor(Math.random() * replies.length)],
        sentAt: new Date().toISOString()
      };
      this.messages$.next([...this.messages$.value, reply]);
    });
  }

  private seedSchedulesAndBookings(): void {
    const schedules: ActivitySchedule[] = [];
    for (const seed of SEED.filter(s => s.activity.approvalStatus === 'APPROVED')) {
      const { activity, slotTimes, capacity } = seed;
      for (let day = 1; day <= DAYS_AHEAD; day++) {
        if ((activity.activityId + day) % 6 === 0) continue; // operator off-days
        slotTimes.forEach((startTime, i) => {
          const slotDate = isoDateOffset(day);
          const bookedSeats = (activity.activityId * 7 + day * 13 + i * 5) % (capacity + 1);
          schedules.push({
            scheduleId: this.scheduleId(activity.activityId, day, i),
            activityId: activity.activityId,
            slotDate,
            startTime,
            maxCapacity: capacity,
            bookedSeats,
            effectivePriceInr: this.priceFor(activity.basePriceInr, slotDate),
            scheduleStatus: bookedSeats >= capacity ? 'FULL' : 'OPEN'
          });
        });
      }
    }
    this.schedules$.next(schedules);

    const T = 101; // mock traveler (traveler@j11.in)
    const b1 = this.seedBooking(1, T, 1001, 3, 0, 2, 'CONFIRMED', 'One of us is a first-time rafter — please pair us with a senior guide.');
    const b2 = this.seedBooking(2, T, 1009, 5, 0, 4, 'CONFIRMED', 'Travelling with parents (60+). Wheelchair at the East Gate if possible.');
    this.seedBooking(3, T, 1005, 2, 0, 2, 'PENDING', 'Vegetarian, no onion-garlic for one person.');
    const b4 = this.seedBooking(4, T, 1011, -18, 0, 3, 'COMPLETED', null);
    this.seedBooking(5, T, 1006, -9, 0, 2, 'CANCELLED', 'Anniversary dinner — window seat please.');

    const fillerIds = this.seedFillerBookings();

    const ago = (hours: number) => new Date(Date.now() - hours * 3_600_000).toISOString();
    const fillerQuestions = [
      'Hi, is there parking near the meeting point?',
      'Can we pay the balance in cash if we add one more person?',
      'Is this suitable for someone with mild knee pain?'
    ];
    const fillerMsgs: CoordinationMessage[] = fillerIds.slice(0, 3).map((bookingId, i) => {
      const b = this.bookings$.value.find(x => x.bookingId === bookingId)!;
      const t = TRAVELER_DIRECTORY.find(x => x.userId === b.travelerId);
      return {
        messageId: 100 + i,
        bookingId,
        senderName: t?.fullName ?? 'Traveler',
        senderRole: 'TRAVELER',
        messageText: fillerQuestions[i],
        sentAt: ago(3 + i * 5)
      };
    });

    this.messages$.next([
      ...fillerMsgs,
      { messageId: 1, bookingId: b1, senderName: 'Aarav Sharma', senderRole: 'TRAVELER', messageText: 'Hi! Is there a locker at the base camp for phones and wallets?', sentAt: ago(30) },
      { messageId: 2, bookingId: b1, senderName: 'Ganga Trails Adventures', senderRole: 'OPERATOR', messageText: 'Namaste Aarav ji! Yes, free lockers are available. We also give you a dry bag on the raft.', sentAt: ago(29) },
      { messageId: 3, bookingId: b2, senderName: 'Taj Heritage Guides', senderRole: 'OPERATOR', messageText: 'Wheelchair is arranged at the East Gate. Please carry original ID for all 4 guests.', sentAt: ago(6) },
      { messageId: 4, bookingId: b4, senderName: 'Kashi Darshan Tours', senderRole: 'OPERATOR', messageText: 'Thank you for joining us! Hope you enjoyed the sunrise on the ghats. 🌅', sentAt: ago(18 * 24) }
    ]);
  }

  private seedBooking(
    bookingId: number,
    travelerId: number,
    activityId: number,
    dayOffset: number,
    slotIdx: number,
    participantCount: number,
    bookingStatus: Booking['bookingStatus'],
    specialNotes: string | null
  ): number {
    const seed = SEED.find(s => s.activity.activityId === activityId)!;
    const slotDate = isoDateOffset(dayOffset);
    const scheduleId = this.scheduleId(activityId, dayOffset, slotIdx);
    let schedule = this.schedules$.value.find(s => s.scheduleId === scheduleId);

    if (!schedule) {
      schedule = {
        scheduleId,
        activityId,
        slotDate,
        startTime: seed.slotTimes[slotIdx],
        maxCapacity: seed.capacity,
        bookedSeats: dayOffset < 0 ? seed.capacity - 2 : 0,
        effectivePriceInr: this.priceFor(seed.activity.basePriceInr, slotDate),
        scheduleStatus: dayOffset < 0 ? 'COMPLETED' : 'OPEN'
      };
      this.schedules$.next([...this.schedules$.value, schedule]);
    }

    if (dayOffset > 0 && (bookingStatus === 'CONFIRMED' || bookingStatus === 'PENDING')) {
      const s = schedule;
      const bookedSeats = Math.min(s.maxCapacity, Math.max(s.bookedSeats, participantCount));
      this.schedules$.next(
        this.schedules$.value.map(x =>
          x.scheduleId === s.scheduleId
            ? { ...x, bookedSeats, scheduleStatus: bookedSeats >= x.maxCapacity ? 'FULL' : 'OPEN' }
            : x
        )
      );
    }

    this.bookings$.next([
      ...this.bookings$.value,
      {
        bookingId,
        bookingRef: `J11-${slotDate.replace(/-/g, '').slice(2)}-${['K7QX', 'TJ4M', 'RF9P', 'VB2N', 'GZ8H'][bookingId - 1] ?? 'AAAA'}`,
        travelerId,
        scheduleId,
        activityTitle: seed.activity.title,
        slotDate,
        participantCount,
        totalAmountInr: schedule.effectivePriceInr * participantCount,
        bookingStatus,
        specialNotes
      }
    ]);
    return bookingId;
  }

  /**
   * Creates bookings from other travelers so every slot's `bookedSeats` is backed by
   * real manifest rows. Returns the ids of filler bookings for operator 201, nearest first.
   */
  private seedFillerBookings(): number[] {
    let rand = 42;
    const next = () => (rand = (rand * 1103515245 + 12345) % 2147483648) / 2147483648;
    const refChars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    const pool = TRAVELER_DIRECTORY.filter(t => t.userId !== 101);
    const created: Booking[] = [];
    let bookingId = 1000;

    const schedules = [...this.schedules$.value]
      .filter(s => s.scheduleStatus === 'OPEN' || s.scheduleStatus === 'FULL')
      .sort((a, b) => (a.slotDate + a.startTime).localeCompare(b.slotDate + b.startTime));

    for (const s of schedules) {
      const activity = SEED.find(x => x.activity.activityId === s.activityId)!.activity;
      const existing = this.bookings$.value
        .filter(b => b.scheduleId === s.scheduleId && (b.bookingStatus === 'CONFIRMED' || b.bookingStatus === 'PENDING'))
        .reduce((sum, b) => sum + b.participantCount, 0);
      let remaining = s.bookedSeats - existing;
      while (remaining > 0) {
        const count = Math.min(remaining, 1 + Math.floor(next() * 4));
        const traveler = pool[Math.floor(next() * pool.length)];
        const suffix = Array.from({ length: 4 }, () => refChars[Math.floor(next() * refChars.length)]).join('');
        created.push({
          bookingId: bookingId++,
          bookingRef: `J11-${s.slotDate.replace(/-/g, '').slice(2)}-${suffix}`,
          travelerId: traveler.userId,
          scheduleId: s.scheduleId,
          activityTitle: activity.title,
          slotDate: s.slotDate,
          participantCount: count,
          totalAmountInr: s.effectivePriceInr * count,
          bookingStatus: next() < 0.12 ? 'PENDING' : 'CONFIRMED',
          specialNotes: FILLER_NOTES[Math.floor(next() * FILLER_NOTES.length)]
        });
        remaining -= count;
      }
    }

    this.bookings$.next([...this.bookings$.value, ...created]);
    const op201Activities = SEED.filter(x => x.activity.operatorId === 201).map(x => x.activity.activityId);
    return created
      .filter(b => op201Activities.includes(schedules.find(s => s.scheduleId === b.scheduleId)!.activityId))
      .map(b => b.bookingId);
  }

  /** Weekend surge pricing: +15 %, rounded to the nearest ₹10. */
  private priceFor(basePriceInr: number, slotDate: string): number {
    return isWeekend(slotDate) ? Math.round((basePriceInr * 1.15) / 10) * 10 : basePriceInr;
  }

  private scheduleId(activityId: number, dayOffset: number, slotIdx: number): number {
    return activityId * 1000 + (dayOffset + 100) * 2 + slotIdx;
  }

  private generateRef(): string {
    const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    const suffix = Array.from({ length: 4 }, () => chars[Math.floor(Math.random() * chars.length)]).join('');
    return `J11-${todayIso().replace(/-/g, '').slice(2)}-${suffix}`;
  }

  private nextId(ids: number[]): number {
    return (ids.length ? Math.max(...ids) : 0) + 1;
  }

  private apiError(status: number, message: string): ApiError {
    return { status, message, timestamp: new Date().toISOString() };
  }
}
