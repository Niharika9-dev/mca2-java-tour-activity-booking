package com.hcl.j11.service;

import com.hcl.j11.config.TimeConfig;
import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.security.AppUserPrincipal;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/** In-memory entities mirroring seed_data.sql (no database needed). */
final class TestFixtures {

    /** 2026-11-20 11:30 IST. */
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-20T06:00:00Z"), TimeConfig.IST);
    static final LocalDate TODAY = LocalDate.now(CLOCK);

    private TestFixtures() {
    }

    static User user(long id, String name, UserRole role) {
        User u = new User(name, name.toLowerCase().replace(' ', '.') + "@j11demo.in", "+91 98765 43210", "hash", role);
        ReflectionTestUtils.setField(u, "userId", id);
        return u;
    }

    static Operator operator(long id, User owner, boolean verified) {
        Operator o = new Operator(owner, "Ganga Trails Adventures");
        ReflectionTestUtils.setField(o, "operatorId", id);
        o.setVerified(verified);
        return o;
    }

    static Activity activity(long id, Operator operator, ApprovalStatus status) {
        Activity a = new Activity(operator, "White Water Rafting: Shivpuri to Rishikesh",
                "Tackle 16 km of Grade III rapids on the Ganga with certified river guides.",
                "Rishikesh", ActivityCategory.ADVENTURE, BigDecimal.valueOf(3), BigDecimal.valueOf(1800),
                "Shivpuri Rafting Base Camp, NH-7, Rishikesh");
        ReflectionTestUtils.setField(a, "activityId", id);
        a.setApprovalStatus(status);
        return a;
    }

    static ActivitySchedule schedule(long id, Activity activity, LocalDate date, int capacity, int alreadyBooked) {
        ActivitySchedule s = new ActivitySchedule(activity, date, LocalTime.of(8, 0), capacity, BigDecimal.valueOf(2070));
        ReflectionTestUtils.setField(s, "scheduleId", id);
        if (alreadyBooked > 0) {
            s.reserveSeats(alreadyBooked);
        }
        return s;
    }

    static Booking booking(long id, User traveler, ActivitySchedule schedule, int count, BookingStatus status) {
        Booking b = new Booking("J11-261128-K7QX", traveler, schedule, count,
                schedule.getEffectivePriceInr().multiply(BigDecimal.valueOf(count)), null);
        ReflectionTestUtils.setField(b, "bookingId", id);
        b.setBookingStatus(status);
        return b;
    }

    static AppUserPrincipal principal(User user) {
        return new AppUserPrincipal(user);
    }
}
