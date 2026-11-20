-- =====================================================================
-- Project J11 : Seed data (Indian context, INR)  — run AFTER schema.sql
--   sqlplus j11_app/<password>@localhost:1521/XEPDB1 @seed_data.sql
--
-- Every account's password is:  password123
-- (BCrypt, cost 10 — verified against Spring Security BCryptPasswordEncoder)
--
-- IDs are explicit so they line up with the Angular mock data
-- (traveler 101, operator 201, activities 1001-1016). Identity columns
-- are re-synced at the end so new rows continue after the seeded IDs.
--
-- EDGE-CASE records (HCL guideline) are tagged "EDGE CASE #n":
--   #1 booking 7013   : NULL special_notes (optional column left empty)
--   #2 activity 1017  : max-length title (120) and description (1000)
--   #3 schedule 5019  : boundary capacity 1 (minimum) — booked to FULL
--   #4 schedule 5020  : boundary capacity 200 (maximum) — zero bookings
--   #5 booking 7017   : max-length special_notes (300); admin has NULL phone
-- =====================================================================

SET DEFINE OFF

-- ---------------------------------------------------------------------
-- USERS
-- ---------------------------------------------------------------------
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (1,   'Platform Admin',          'admin@j11.in',              NULL,              '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'ADMIN',    TIMESTAMP '2025-01-05 09:00:00');

-- Travelers
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (101, 'Aarav Sharma',            'traveler@j11.in',           '+91 98765 43210', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-02-11 10:15:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (301, 'Priya Nair',              'priya.nair@j11demo.in',     '+91 98450 12345', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-03-02 08:40:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (302, 'Rohan Mehta',             'rohan.mehta@j11demo.in',    '+91 98200 45678', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-03-18 19:05:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (303, 'Ananya Iyer',             'ananya.iyer@j11demo.in',    '+91 99400 23456', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-04-07 12:20:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (304, 'Vikram Singh Rathore',    'vikram.rathore@j11demo.in', '+91 94140 34567', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-05-21 16:45:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (305, 'Sneha Kulkarni',          'sneha.kulkarni@j11demo.in', '+91 98220 56789', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-06-30 09:10:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (306, 'Arjun Reddy',             'arjun.reddy@j11demo.in',    '+91 98490 67890', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-08-14 21:30:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (307, 'Fatima Sheikh',           'fatima.sheikh@j11demo.in',  '+91 98670 78901', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-09-03 07:55:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (308, 'Karan Malhotra',          'karan.malhotra@j11demo.in', '+91 98110 89012', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-10-19 13:00:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (309, 'Meera Banerjee',          'meera.banerjee@j11demo.in', '+91 98300 90123', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-11-25 18:35:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (310, 'Siddharth Joshi',         'siddharth.joshi@j11demo.in','+91 97690 11223', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2025-07-08 11:25:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (311, 'Divya Menon',             'divya.menon@j11demo.in',    '+91 94470 22334', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2026-01-12 10:05:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (312, 'Harpreet Kaur',           'harpreet.kaur@j11demo.in',  '+91 98140 33445', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'TRAVELER', TIMESTAMP '2026-02-27 15:50:00');

-- Operator owners (login accounts)
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (201, 'Rakesh Negi',             'operator@j11.in',           '+91 99887 76655', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'OPERATOR', TIMESTAMP '2025-01-20 09:30:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (202, 'Kavita Shekhawat',        'jaipur.ops@j11.in',         '+91 94141 55667', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'OPERATOR', TIMESTAMP '2025-01-22 11:00:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (203, 'Joaquim D''Souza',        'goa.ops@j11.in',            '+91 98221 44556', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'OPERATOR', TIMESTAMP '2025-01-25 14:15:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (204, 'Shivendra Mishra',        'varanasi.ops@j11.in',       '+91 94150 66778', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'OPERATOR', TIMESTAMP '2025-02-01 08:45:00');
INSERT INTO users (user_id, full_name, email, phone, password_hash, role, created_at) VALUES
  (205, 'Imran Qureshi',           'agra.ops@j11.in',           '+91 98370 77889', '$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK', 'OPERATOR', TIMESTAMP '2025-02-03 17:20:00');

-- ---------------------------------------------------------------------
-- OPERATORS  (operator_id = owning user_id, matching the Angular mocks)
-- ---------------------------------------------------------------------
INSERT INTO operators (operator_id, user_id, business_name, city, rating, review_count, operating_since, languages, is_verified) VALUES
  (201, 201, 'Ganga Trails Adventures',  'Rishikesh', 4.8, 1264, 2014, 'Hindi, English',          1);
INSERT INTO operators (operator_id, user_id, business_name, city, rating, review_count, operating_since, languages, is_verified) VALUES
  (202, 202, 'Pink City Heritage Walks', 'Jaipur',    4.7,  892, 2016, 'Hindi, English, French',  1);
INSERT INTO operators (operator_id, user_id, business_name, city, rating, review_count, operating_since, languages, is_verified) VALUES
  (203, 203, 'Konkan Coast Experiences', 'Goa',       4.6, 1530, 2012, 'Konkani, English, Hindi', 1);
INSERT INTO operators (operator_id, user_id, business_name, city, rating, review_count, operating_since, languages, is_verified) VALUES
  (204, 204, 'Kashi Darshan Tours',      'Varanasi',  4.9,  711, 2017, 'Hindi, English, Bengali', 1);
INSERT INTO operators (operator_id, user_id, business_name, city, rating, review_count, operating_since, languages, is_verified) VALUES
  (205, 205, 'Taj Heritage Guides',      'Agra',      4.7, 2048, 2010, 'Hindi, English, Spanish', 1);

-- ---------------------------------------------------------------------
-- ACTIVITIES
-- ---------------------------------------------------------------------
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1001, 201, 'White Water Rafting: Shivpuri to Rishikesh',
   'Tackle 16 km of Grade III rapids on the Ganga, including Roller Coaster and Golf Course, with certified river guides, ending with a cliff-jump stop and a riverside chai.',
   'Rishikesh', 'ADVENTURE', 3, 1800, 'Shivpuri Rafting Base Camp, NH-7, Rishikesh', 'APPROVED', TIMESTAMP '2025-02-10 10:00:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1002, 201, 'Sunrise Yoga & Triveni Ghat Ganga Aarti',
   'Begin with a gentle Hatha yoga session overlooking the Ganga, then join the evening Maha Aarti at Triveni Ghat with a local guide explaining the rituals.',
   'Rishikesh', 'CULTURAL', 2.5, 899, 'Parmarth Niketan Main Gate, Swarg Ashram', 'APPROVED', TIMESTAMP '2025-02-10 10:05:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1003, 201, 'Kunjapuri Temple Sunrise Trek',
   'A pre-dawn drive and short trek to Kunjapuri Devi temple for a sweeping Himalayan sunrise over the Bandarpunch and Chaukhamba peaks.',
   'Rishikesh', 'ADVENTURE', 5, 1299, 'Tapovan Chowk, near Laxman Jhula Road', 'APPROVED', TIMESTAMP '2025-02-12 09:30:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1004, 202, 'Amber Fort & Nahargarh Heritage Walk',
   'Explore the Rajput grandeur of Amber Fort - Sheesh Mahal, Ganesh Pol and the zenana - then walk the ramparts to Jaigarh for views over the Aravallis.',
   'Jaipur', 'HERITAGE', 4, 1499, 'Suraj Pol Entrance, Amber Fort, Jaipur', 'APPROVED', TIMESTAMP '2025-02-15 11:00:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1005, 202, 'Old Jaipur Street Food Trail',
   'Taste your way through the Pink City bazaars - pyaaz kachori, clay-pot lassi, ghewar and Rajasthani kadhi - with a food historian as your host.',
   'Jaipur', 'FOOD', 3, 1199, 'Badi Chaupar, opposite Hawa Mahal Road', 'APPROVED', TIMESTAMP '2025-02-15 11:10:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1006, 203, 'Mandovi Sunset Cruise & Konkani Dinner',
   'Sail the Mandovi river at sunset with live Goan folk music and dekhni dance, followed by a Konkani fish-curry-rice dinner at a riverside shack.',
   'Goa', 'SIGHTSEEING', 3, 2499, 'Santa Monica Jetty, Panaji', 'APPROVED', TIMESTAMP '2025-02-20 12:00:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1007, 203, 'Fontainhas Latin Quarter Walk & Feni Tasting',
   'Wander the pastel lanes of Fontainhas, the Portuguese-era quarter of Panaji, hear stories of its azulejo tiles and chapels, and finish with a guided cashew feni tasting.',
   'Goa', 'CULTURAL', 2.5, 1399, 'Our Lady of the Immaculate Conception Church steps, Panaji', 'APPROVED', TIMESTAMP '2025-02-20 12:05:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1008, 203, 'Grande Island Snorkelling & Dolphin Trip',
   'Speedboat out to Grande Island for snorkelling over coral reefs, dolphin spotting on the way, and a beach BBQ lunch with fresh catch or paneer.',
   'Goa', 'ADVENTURE', 6, 3299, 'Sinquerim Jetty, near Fort Aguada, Candolim', 'APPROVED', TIMESTAMP '2025-02-21 09:45:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1009, 205, 'Taj Mahal Sunrise Guided Tour',
   'Beat the crowds and watch the marble of the Taj Mahal turn from rose to gold at sunrise, with a historian guide covering Mughal architecture and the Mehtab Bagh view.',
   'Agra', 'HERITAGE', 3, 2199, 'Taj Mahal East Gate Ticket Counter, Agra', 'APPROVED', TIMESTAMP '2025-02-25 08:00:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1010, 205, 'Mughlai Food Walk in Kinari Bazaar',
   'Dive into the old city of Agra for petha, bedai, Mughlai kebabs and the famous Agra chaat with a local foodie host.',
   'Agra', 'FOOD', 2.5, 999, 'Jama Masjid Main Steps, Kinari Bazaar, Agra', 'APPROVED', TIMESTAMP '2025-02-25 08:10:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1011, 204, 'Dawn Boat Ride on the Ganges',
   'Glide past 84 ghats at first light in a traditional wooden boat - witness morning rituals, Manikarnika Ghat and the city waking up along the river.',
   'Varanasi', 'SIGHTSEEING', 2, 799, 'Dashashwamedh Ghat, near the Aarti Platform', 'APPROVED', TIMESTAMP '2025-03-01 07:00:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1012, 204, 'Ancient Lanes & Kashi Vishwanath Corridor Walk',
   'Navigate the labyrinthine galis of Kashi - silk weavers, hidden shrines, kachori-sabzi breakfasts - ending at the Kashi Vishwanath Corridor.',
   'Varanasi', 'CULTURAL', 3, 1099, 'Godowlia Chowk, near the Police Booth', 'APPROVED', TIMESTAMP '2025-03-01 07:05:00');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status) VALUES
  (1013, 203, 'Dudhsagar Waterfall Jeep Safari',
   'Ride a 4x4 through Bhagwan Mahavir Wildlife Sanctuary to the four-tiered Dudhsagar Falls, with a swim in the plunge pool (season permitting) and a spice-plantation lunch.',
   'Goa', 'ADVENTURE', 7, 2799, 'Collem Railway Station Forecourt, South Goa', 'PENDING');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status) VALUES
  (1014, 201, 'Bungee Jumping at Mohan Chatti',
   'Leap from an 83 m cantilever platform above the Hiul river gorge, supervised by internationally trained jump masters, with return transfers from Tapovan.',
   'Rishikesh', 'ADVENTURE', 3, 3700, 'Ganga Trails Office, Tapovan, Rishikesh', 'PENDING');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status) VALUES
  (1015, 202, 'Hot Air Balloon Ride over Amber Valley',
   'Float over the Aravalli hills, Amber Fort and rural Rajasthan villages at sunrise, followed by a celebratory breakfast where the balloon lands.',
   'Jaipur', 'SIGHTSEEING', 3.5, 14500, 'Pink City Heritage Walks Desk, Amer Road, Jaipur', 'PENDING');
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderation_reason, moderated_at) VALUES
  (1016, 204, 'Night Photography Walk on the Ghats',
   'Photograph Varanasi after dark along the ghats with a local photographer.',
   'Varanasi', 'SIGHTSEEING', 2, 650, 'Assi Ghat', 'REJECTED',
   'Description and itinerary are too thin. Please add the route, safety arrangements for night-time ghats and what is included.',
   TIMESTAMP '2026-11-18 10:30:00');

-- EDGE CASE #2: title exactly 120 chars, description exactly 1000 chars
INSERT INTO activities (activity_id, operator_id, title, description, city, category, duration_hours, base_price_inr, meeting_point, approval_status, moderated_at) VALUES
  (1017, 203,
   RPAD('Goa Grand Heritage Explorer: Old Goa Churches, Spice Farm Lunch, Chorao Island Birding and Mandovi Sunset Cruise', 120, '.'),
   RPAD('EDGE CASE max-length description. A full-day Goa heritage circuit covering the Basilica of Bom Jesus, Se Cathedral and the Church of St Cajetan in Old Goa, a guided spice plantation walk with a traditional Goan thali, a canoe crossing to Chorao Island for the Salim Ali Bird Sanctuary, and an evening Mandovi cruise.', 1000, ' Book early during the peak winter season.'),
   'Goa', 'HERITAGE', 10, 4999, 'Basilica of Bom Jesus Main Gate, Old Goa', 'APPROVED', TIMESTAMP '2026-10-01 09:00:00');

-- ---------------------------------------------------------------------
-- ITINERARY STEPS & INCLUSIONS  (Stage 2 — tour detail view; order is 0-based)
-- ---------------------------------------------------------------------
INSERT ALL
  INTO activity_itinerary_steps VALUES (1001, 0, 'Check-in & safety briefing', 'Meet the river guides, sign waivers and get fitted with helmets, life jackets and paddles.')
  INTO activity_itinerary_steps VALUES (1001, 1, 'Paddle training on calm water', 'Learn commands, rescue drills and paddling technique before the first rapid.')
  INTO activity_itinerary_steps VALUES (1001, 2, 'Shoot the rapids', 'Roller Coaster, Golf Course, Club House and Return to Sender - 16 km of white water.')
  INTO activity_itinerary_steps VALUES (1001, 3, 'Cliff jump & chai stop', 'Optional cliff jump at a calm stretch, then ginger chai on the sand before the final leg to Laxman Jhula.')
  INTO activity_inclusions VALUES (1001, 0, 'Certified guide & kayak support')
  INTO activity_inclusions VALUES (1001, 1, 'All safety gear')
  INTO activity_inclusions VALUES (1001, 2, 'Return transfer to Tapovan')
  INTO activity_inclusions VALUES (1001, 3, 'Masala chai & snacks')
  INTO activity_itinerary_steps VALUES (1002, 0, 'Welcome & intention setting', 'Introductions with your yoga acharya by the river.')
  INTO activity_itinerary_steps VALUES (1002, 1, 'Hatha yoga & pranayama', '60 minutes of beginner-friendly asanas and breathwork.')
  INTO activity_itinerary_steps VALUES (1002, 2, 'Walk to Triveni Ghat', 'Short walk through the ashram lanes with stories of Rishikesh.')
  INTO activity_itinerary_steps VALUES (1002, 3, 'Ganga Aarti', 'Reserved spot for the aarti and a diya offering on the river.')
  INTO activity_inclusions VALUES (1002, 0, 'Yoga mat')
  INTO activity_inclusions VALUES (1002, 1, 'Diya & flowers for offering')
  INTO activity_inclusions VALUES (1002, 2, 'Herbal tea')
  INTO activity_itinerary_steps VALUES (1003, 0, 'Pickup from Tapovan', 'Drive 25 km uphill in a shared jeep.')
  INTO activity_itinerary_steps VALUES (1003, 1, 'Trek to the summit', 'Climb about 300 steps to the temple at 1,676 m.')
  INTO activity_itinerary_steps VALUES (1003, 2, 'Himalayan sunrise', 'Panoramic sunrise over the Garhwal Himalaya.')
  INTO activity_itinerary_steps VALUES (1003, 3, 'Breakfast & return', 'Aloo paratha breakfast at a hillside dhaba before the drive back.')
  INTO activity_inclusions VALUES (1003, 0, 'Jeep transfers')
  INTO activity_inclusions VALUES (1003, 1, 'Trek leader')
  INTO activity_inclusions VALUES (1003, 2, 'Breakfast')
  INTO activity_itinerary_steps VALUES (1004, 0, 'Meet at Suraj Pol', 'Your licensed guide introduces the Kachwaha dynasty.')
  INTO activity_itinerary_steps VALUES (1004, 1, 'Amber Fort palaces', 'Diwan-i-Aam, Sheesh Mahal and the Ganesh Pol gateway.')
  INTO activity_itinerary_steps VALUES (1004, 2, 'Rampart walk', 'Walk the old fortification path toward Jaigarh.')
  INTO activity_itinerary_steps VALUES (1004, 3, 'Rajasthani chai break', 'Kulhad chai overlooking Maota Lake.')
  INTO activity_inclusions VALUES (1004, 0, 'Licensed heritage guide')
  INTO activity_inclusions VALUES (1004, 1, 'Monument entry tickets')
  INTO activity_inclusions VALUES (1004, 2, 'Kulhad chai')
  INTO activity_itinerary_steps VALUES (1005, 0, 'Hawa Mahal photo stop', 'Begin at the Palace of Winds at golden hour.')
  INTO activity_itinerary_steps VALUES (1005, 1, 'Johari Bazaar tastings', 'Kachori, mirchi vada and dal pakwan.')
  INTO activity_itinerary_steps VALUES (1005, 2, 'Sweets & lassi', 'Ghewar, mawa kachori and a clay-pot lassi.')
  INTO activity_itinerary_steps VALUES (1005, 3, 'Dinner thali', 'End with a mini Rajasthani thali.')
  INTO activity_inclusions VALUES (1005, 0, '8+ tastings')
  INTO activity_inclusions VALUES (1005, 1, 'Bottled water')
  INTO activity_inclusions VALUES (1005, 2, 'Food historian host')
  INTO activity_itinerary_steps VALUES (1006, 0, 'Board at Panaji jetty', 'Welcome drink and seating on the upper deck.')
  INTO activity_itinerary_steps VALUES (1006, 1, 'Sunset sail', 'Cruise past Reis Magos fort toward the Aguada lighthouse.')
  INTO activity_itinerary_steps VALUES (1006, 2, 'Live folk performance', 'Fugdi and dekhni dances with a live band.')
  INTO activity_itinerary_steps VALUES (1006, 3, 'Konkani dinner', 'Xitt kodi (fish curry rice) or veg thali at a riverside shack.')
  INTO activity_inclusions VALUES (1006, 0, 'Cruise ticket')
  INTO activity_inclusions VALUES (1006, 1, 'Welcome drink')
  INTO activity_inclusions VALUES (1006, 2, 'Dinner (veg / non-veg)')
SELECT 1 FROM dual;

INSERT ALL
  INTO activity_itinerary_steps VALUES (1007, 0, 'Church Square', 'Start at the iconic white church in Panaji.')
  INTO activity_itinerary_steps VALUES (1007, 1, 'Fontainhas lanes', 'Heritage homes, azulejo tiles and the Sao Sebastiao chapel.')
  INTO activity_itinerary_steps VALUES (1007, 2, 'Artisan stop', 'Visit a family-run tile-painting studio.')
  INTO activity_itinerary_steps VALUES (1007, 3, 'Feni tasting', 'Taste cashew and coconut feni with Goan snacks (adults only).')
  INTO activity_inclusions VALUES (1007, 0, 'Local storyteller guide')
  INTO activity_inclusions VALUES (1007, 1, 'Feni tasting flight')
  INTO activity_inclusions VALUES (1007, 2, 'Goan snacks')
  INTO activity_itinerary_steps VALUES (1008, 0, 'Boat departure', 'Safety briefing and speedboat ride along the coast.')
  INTO activity_itinerary_steps VALUES (1008, 1, 'Dolphin spotting', 'Look out for humpback dolphins near Bat Island.')
  INTO activity_itinerary_steps VALUES (1008, 2, 'Snorkelling', 'Guided snorkelling at Grande Island reefs.')
  INTO activity_itinerary_steps VALUES (1008, 3, 'Beach BBQ lunch', 'Grilled fish or paneer, rice and salads on the beach.')
  INTO activity_inclusions VALUES (1008, 0, 'Snorkel gear')
  INTO activity_inclusions VALUES (1008, 1, 'Life jackets')
  INTO activity_inclusions VALUES (1008, 2, 'BBQ lunch')
  INTO activity_inclusions VALUES (1008, 3, 'Lifeguard')
  INTO activity_itinerary_steps VALUES (1009, 0, 'East Gate entry', 'Skip-the-line entry with pre-booked tickets.')
  INTO activity_itinerary_steps VALUES (1009, 1, 'Sunrise at the Taj', 'Golden-hour photos from the Diana bench and the riverside terrace.')
  INTO activity_itinerary_steps VALUES (1009, 2, 'Mausoleum & mosque', 'Pietra dura inlay, calligraphy and the guest house mosque.')
  INTO activity_itinerary_steps VALUES (1009, 3, 'Breakfast', 'Bedai-jalebi breakfast at a local favourite.')
  INTO activity_inclusions VALUES (1009, 0, 'ASI entry ticket')
  INTO activity_inclusions VALUES (1009, 1, 'Historian guide')
  INTO activity_inclusions VALUES (1009, 2, 'Shoe covers & water')
  INTO activity_inclusions VALUES (1009, 3, 'Breakfast')
  INTO activity_itinerary_steps VALUES (1010, 0, 'Jama Masjid', 'Brief history of the 1648 mosque.')
  INTO activity_itinerary_steps VALUES (1010, 1, 'Chaat corner', 'Aloo tikki, dahi bhalla and golgappe.')
  INTO activity_itinerary_steps VALUES (1010, 2, 'Kebab lane', 'Seekh and shami kebabs off the coals.')
  INTO activity_itinerary_steps VALUES (1010, 3, 'Petha finale', 'Taste five varieties of Agra petha.')
  INTO activity_inclusions VALUES (1010, 0, '10 tastings')
  INTO activity_inclusions VALUES (1010, 1, 'Host')
  INTO activity_inclusions VALUES (1010, 2, 'Bottled water')
  INTO activity_itinerary_steps VALUES (1011, 0, 'Board at Dashashwamedh', 'Meet your boatman and guide.')
  INTO activity_itinerary_steps VALUES (1011, 1, 'Ghats at sunrise', 'Assi to Manikarnika - stories of each ghat.')
  INTO activity_itinerary_steps VALUES (1011, 2, 'Diya offering', 'Float a leaf-boat diya on the river.')
  INTO activity_itinerary_steps VALUES (1011, 3, 'Return & chai', 'Kulhad chai on the ghat steps.')
  INTO activity_inclusions VALUES (1011, 0, 'Private-style rowing boat')
  INTO activity_inclusions VALUES (1011, 1, 'Guide')
  INTO activity_inclusions VALUES (1011, 2, 'Diya')
  INTO activity_inclusions VALUES (1011, 3, 'Chai')
  INTO activity_itinerary_steps VALUES (1012, 0, 'Godowlia Chowk', 'Meet your Banarasi guide.')
  INTO activity_itinerary_steps VALUES (1012, 1, 'Silk weavers', 'Watch a Banarasi saree being woven on a handloom.')
  INTO activity_itinerary_steps VALUES (1012, 2, 'Kachori breakfast', 'Kachori-sabzi and jalebi at a century-old shop.')
  INTO activity_itinerary_steps VALUES (1012, 3, 'Vishwanath Corridor', 'Walk the corridor from the ghat to the temple precinct.')
  INTO activity_inclusions VALUES (1012, 0, 'Guide')
  INTO activity_inclusions VALUES (1012, 1, 'Breakfast')
  INTO activity_inclusions VALUES (1012, 2, 'Weaver visit')
SELECT 1 FROM dual;

INSERT ALL
  INTO activity_itinerary_steps VALUES (1013, 0, 'Collem pickup', 'Board forest-department-registered 4x4 jeeps.')
  INTO activity_itinerary_steps VALUES (1013, 1, 'Jungle drive', 'Cross streams and forest trails inside the sanctuary.')
  INTO activity_itinerary_steps VALUES (1013, 2, 'Dudhsagar Falls', 'Time at the falls and plunge pool.')
  INTO activity_itinerary_steps VALUES (1013, 3, 'Spice plantation lunch', 'Goan buffet lunch at a spice farm.')
  INTO activity_inclusions VALUES (1013, 0, '4x4 jeep')
  INTO activity_inclusions VALUES (1013, 1, 'Forest entry fee')
  INTO activity_inclusions VALUES (1013, 2, 'Life jacket')
  INTO activity_inclusions VALUES (1013, 3, 'Lunch')
  INTO activity_itinerary_steps VALUES (1014, 0, 'Transfer to Mohan Chatti', '25 km drive from Tapovan.')
  INTO activity_itinerary_steps VALUES (1014, 1, 'Weigh-in & briefing', 'Medical declaration, weight check and harness fitting.')
  INTO activity_itinerary_steps VALUES (1014, 2, 'The jump', '83 m free fall above the river gorge.')
  INTO activity_itinerary_steps VALUES (1014, 3, 'Certificate & video', 'Jump certificate; video available on request.')
  INTO activity_inclusions VALUES (1014, 0, 'Return transfer')
  INTO activity_inclusions VALUES (1014, 1, 'Jump certificate')
  INTO activity_inclusions VALUES (1014, 2, 'Safety gear')
  INTO activity_itinerary_steps VALUES (1015, 0, 'Hotel pickup', 'Early-morning pickup from central Jaipur hotels.')
  INTO activity_itinerary_steps VALUES (1015, 1, 'Inflation & launch', 'Watch the balloon inflate at the launch site.')
  INTO activity_itinerary_steps VALUES (1015, 2, 'Flight', 'Approximately 60 minutes over the Amber valley.')
  INTO activity_itinerary_steps VALUES (1015, 3, 'Landing breakfast', 'Rajasthani breakfast where we land.')
  INTO activity_inclusions VALUES (1015, 0, 'Hotel transfers')
  INTO activity_inclusions VALUES (1015, 1, 'DGCA-licensed pilot')
  INTO activity_inclusions VALUES (1015, 2, 'Breakfast')
  INTO activity_inclusions VALUES (1015, 3, 'Flight certificate')
  INTO activity_itinerary_steps VALUES (1017, 0, 'Old Goa churches', 'Basilica of Bom Jesus, Se Cathedral and the Church of St Cajetan.')
  INTO activity_itinerary_steps VALUES (1017, 1, 'Spice farm lunch', 'Guided plantation walk and a traditional Goan thali.')
  INTO activity_itinerary_steps VALUES (1017, 2, 'Chorao Island birding', 'Canoe crossing to the Salim Ali Bird Sanctuary.')
  INTO activity_itinerary_steps VALUES (1017, 3, 'Mandovi sunset cruise', 'Evening cruise with Goan folk music.')
  INTO activity_inclusions VALUES (1017, 0, 'AC transport all day')
  INTO activity_inclusions VALUES (1017, 1, 'Heritage guide')
  INTO activity_inclusions VALUES (1017, 2, 'Lunch & cruise ticket')
SELECT 1 FROM dual;

-- ---------------------------------------------------------------------
-- ACTIVITY_SCHEDULES  (weekend +15 %, festive +30 %, rounded to Rs 10)
-- booked_seats is recalculated from BOOKINGS at the end of this script.
-- ---------------------------------------------------------------------
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5001, 1001, DATE '2026-11-28', '08:00', 16, 2070, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5002, 1001, DATE '2026-11-28', '13:00', 16, 2070, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5003, 1001, DATE '2026-12-02', '08:00', 16, 1800, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5004, 1002, DATE '2026-11-25', '06:00', 20,  899, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5005, 1003, DATE '2026-11-29', '04:30', 12, 1490, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5006, 1004, DATE '2026-11-26', '08:30', 15, 1499, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5007, 1005, DATE '2026-11-27', '17:00', 12, 1199, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5008, 1006, DATE '2026-12-05', '17:30', 30, 2870, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5009, 1006, DATE '2026-12-31', '17:30', 30, 3250, 'OPEN');  -- New Year's Eve (festive)
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5010, 1007, DATE '2026-12-03', '09:00', 14, 1399, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5011, 1008, DATE '2026-12-10', '08:00', 24, 3299, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5012, 1009, DATE '2026-11-30', '05:45', 18, 2199, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5013, 1010, DATE '2026-12-01', '18:00', 10,  999, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5014, 1011, DATE '2026-11-24', '05:30', 10,  799, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5015, 1012, DATE '2026-12-04', '07:30', 12, 1099, 'OPEN');
-- Past trips
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5016, 1011, DATE '2025-12-14', '05:30', 10,  919, 'COMPLETED');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5017, 1006, DATE '2026-03-14', '17:30', 30, 2870, 'COMPLETED');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5018, 1001, DATE '2025-10-12', '08:00', 16, 2070, 'COMPLETED');
-- EDGE CASE #3: minimum capacity (1) — becomes FULL after recalculation
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5019, 1004, DATE '2026-12-06', '14:30',   1, 1720, 'OPEN');
-- EDGE CASE #4: maximum capacity (200), no bookings
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5020, 1008, DATE '2026-12-12', '08:00', 200, 3790, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5021, 1017, DATE '2026-12-15', '09:00', 12, 4999, 'OPEN');
-- More upcoming slots (Dec 2026 - Jan 2027) so the catalog, date filter and
-- booking flow keep working out of the box well after 2026-11-20.
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5023, 1001, DATE '2026-12-16', '08:00', 16, 1800, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5024, 1001, DATE '2027-01-09', '08:00', 16, 2070, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5025, 1002, DATE '2026-12-09', '06:00', 20,  899, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5026, 1002, DATE '2027-01-16', '17:30', 20, 1030, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5027, 1003, DATE '2026-12-13', '04:30', 12, 1490, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5028, 1003, DATE '2027-01-09', '04:30', 12, 1490, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5029, 1004, DATE '2026-12-16', '08:30', 15, 1499, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5030, 1004, DATE '2027-01-26', '08:30', 15, 1950, 'OPEN');  -- Republic Day (festive)
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5031, 1005, DATE '2026-12-19', '17:00', 12, 1380, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5032, 1005, DATE '2027-01-13', '17:00', 12, 1199, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5033, 1006, DATE '2027-01-09', '17:30', 30, 2870, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5034, 1007, DATE '2026-12-19', '16:00', 14, 1610, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5035, 1008, DATE '2027-01-16', '08:00', 24, 3790, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5036, 1009, DATE '2026-12-09', '05:45', 18, 2199, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5037, 1009, DATE '2027-01-06', '05:45', 18, 2199, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5038, 1010, DATE '2026-12-19', '18:00', 10, 1150, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5039, 1011, DATE '2026-12-16', '05:30', 10,  799, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5040, 1011, DATE '2027-01-16', '17:45', 10,  920, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5041, 1012, DATE '2026-12-20', '07:30', 12, 1260, 'OPEN');
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5042, 1017, DATE '2027-01-20', '09:00', 12, 4999, 'OPEN');
-- Operator-cancelled trip (bad weather)
INSERT INTO activity_schedules (schedule_id, activity_id, slot_date, start_time, max_capacity, effective_price_inr, schedule_status) VALUES (5022, 1001, DATE '2026-12-08', '08:00', 16, 1800, 'CANCELLED');

-- ---------------------------------------------------------------------
-- BOOKINGS  (total = effective_price_inr x participant_count)
-- ---------------------------------------------------------------------
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7001, 'J11-261128-K7QX', 101, 5001, 2,  4140, 'CONFIRMED', 'One of us is a first-time rafter - please pair us with a senior guide.', TIMESTAMP '2026-11-10 09:12:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7002, 'J11-261130-TJ4M', 101, 5012, 4,  8796, 'CONFIRMED', 'Travelling with parents (60+). Wheelchair at the East Gate if possible.', TIMESTAMP '2026-11-12 18:40:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7003, 'J11-261127-RF9P', 101, 5007, 2,  2398, 'PENDING',   'Vegetarian, no onion-garlic for one person.', TIMESTAMP '2026-11-19 21:05:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7004, 'J11-251214-VB2N', 101, 5016, 3,  2757, 'COMPLETED', NULL, TIMESTAMP '2025-12-01 08:00:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at, cancelled_at) VALUES
  (7005, 'J11-260314-GZ8H', 101, 5017, 2,  5740, 'CANCELLED', 'Anniversary dinner - window seat please.', TIMESTAMP '2026-03-01 12:00:00', TIMESTAMP '2026-03-10 16:20:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7006, 'J11-261128-P3LM', 301, 5001, 3,  6210, 'CONFIRMED', 'Vegetarian meals please.', TIMESTAMP '2026-11-08 10:30:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7007, 'J11-261128-H8WD', 302, 5002, 4,  8280, 'CONFIRMED', NULL, TIMESTAMP '2026-11-09 14:15:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7008, 'J11-261125-Q2ZS', 303, 5004, 2,  1798, 'CONFIRMED', 'First-timer - a little nervous!', TIMESTAMP '2026-11-15 07:45:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7009, 'J11-261126-M5TA', 304, 5006, 5,  7495, 'CONFIRMED', 'One senior citizen in the group.', TIMESTAMP '2026-11-11 19:00:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7010, 'J11-261205-C9RX', 305, 5008, 6, 17220, 'CONFIRMED', 'Celebrating a birthday.', TIMESTAMP '2026-11-14 22:10:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7011, 'J11-261231-N4EY', 306, 5009, 4, 13000, 'CONFIRMED', 'Jain food - no root vegetables.', TIMESTAMP '2026-11-16 11:25:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7012, 'J11-261130-B7KU', 307, 5012, 2,  4398, 'CONFIRMED', NULL, TIMESTAMP '2026-11-17 06:55:00');
-- EDGE CASE #1: optional special_notes explicitly NULL
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7013, 'J11-261124-W6FJ', 308, 5014, 3,  2397, 'CONFIRMED', NULL, TIMESTAMP '2026-11-18 20:30:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7014, 'J11-261201-D3VP', 309, 5013, 2,  1998, 'PENDING',   NULL, TIMESTAMP '2026-11-20 08:05:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7015, 'J11-251012-R8NB', 310, 5018, 2,  4140, 'COMPLETED', 'Travelling with a 6-year-old.', TIMESTAMP '2025-09-28 13:40:00');
-- EDGE CASE #3 (cont.): single booking fills the capacity-1 slot exactly
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7016, 'J11-261206-X1AA', 311, 5019, 1,  1720, 'CONFIRMED', NULL, TIMESTAMP '2026-11-19 09:00:00');
-- EDGE CASE #5: special_notes at the 300-character maximum
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at) VALUES
  (7017, 'J11-261203-Z9QQ', 312, 5010, 1,  1399, 'CONFIRMED',
   RPAD('EDGE CASE max-length notes: Please arrange a female guide if possible, I am travelling solo. I am allergic to cashew and peanuts, so I will skip the feni tasting. I may arrive 10 minutes late as my train from Madgaon reaches at 08:40.', 300, ' Thanks!'),
   TIMESTAMP '2026-11-19 17:45:00');
INSERT INTO bookings (booking_id, booking_ref, traveler_id, schedule_id, participant_count, total_amount_inr, booking_status, special_notes, created_at, cancelled_at) VALUES
  (7018, 'J11-261208-L4CC', 301, 5022, 2,  3600, 'CANCELLED', NULL, TIMESTAMP '2026-11-05 10:00:00', TIMESTAMP '2026-11-19 07:30:00');

-- ---------------------------------------------------------------------
-- PAYMENTS
-- ---------------------------------------------------------------------
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9001, 7001, 'UPI',        4140, 'SUCCESS', 'UPI-261110-418203', TIMESTAMP '2026-11-10 09:13:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9002, 7002, 'CARD',       8796, 'SUCCESS', 'CRD-261112-772910', TIMESTAMP '2026-11-12 18:41:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref)           VALUES (9003, 7003, 'UPI',        2398, 'INITIATED', 'UPI-261119-550127');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9004, 7004, 'NETBANKING', 2757, 'SUCCESS', 'NB-251201-301884',  TIMESTAMP '2025-12-01 08:02:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at, refunded_at) VALUES (9005, 7005, 'UPI', 5740, 'REFUNDED', 'UPI-260301-660421', TIMESTAMP '2026-03-01 12:01:00', TIMESTAMP '2026-03-12 10:00:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9006, 7006, 'UPI',        6210, 'SUCCESS', 'UPI-261108-129935', TIMESTAMP '2026-11-08 10:31:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9007, 7007, 'CARD',       8280, 'SUCCESS', 'CRD-261109-904452', TIMESTAMP '2026-11-09 14:16:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9008, 7008, 'UPI',        1798, 'SUCCESS', 'UPI-261115-338170', TIMESTAMP '2026-11-15 07:46:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9009, 7009, 'NETBANKING', 7495, 'SUCCESS', 'NB-261111-845019',  TIMESTAMP '2026-11-11 19:02:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9010, 7010, 'CARD',      17220, 'SUCCESS', 'CRD-261114-217766', TIMESTAMP '2026-11-14 22:11:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9011, 7011, 'UPI',       13000, 'SUCCESS', 'UPI-261116-990314', TIMESTAMP '2026-11-16 11:26:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9012, 7012, 'UPI',        4398, 'SUCCESS', 'UPI-261117-482257', TIMESTAMP '2026-11-17 06:56:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9013, 7013, 'NETBANKING', 2397, 'SUCCESS', 'NB-261118-610903',  TIMESTAMP '2026-11-18 20:31:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref)           VALUES (9014, 7014, 'CARD',       1998, 'INITIATED', 'CRD-261120-115648');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9015, 7015, 'UPI',        4140, 'SUCCESS', 'UPI-250928-702389', TIMESTAMP '2025-09-28 13:41:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9016, 7016, 'UPI',        1720, 'SUCCESS', 'UPI-261119-443870', TIMESTAMP '2026-11-19 09:01:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at) VALUES (9017, 7017, 'CARD',       1399, 'SUCCESS', 'CRD-261119-381025', TIMESTAMP '2026-11-19 17:46:00');
INSERT INTO payments (payment_id, booking_id, payment_mode, amount_inr, payment_status, transaction_ref, paid_at, refunded_at) VALUES (9018, 7018, 'UPI', 3600, 'REFUNDED', 'UPI-261105-257731', TIMESTAMP '2026-11-05 10:01:00', TIMESTAMP '2026-11-19 07:35:00');

-- ---------------------------------------------------------------------
-- COORDINATION_MESSAGES
-- ---------------------------------------------------------------------
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8001, 7001, 101, 'TRAVELER', 'Hi! Is there a locker at the base camp for phones and wallets?', TIMESTAMP '2026-11-18 03:10:00');
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8002, 7001, 201, 'OPERATOR', 'Namaste Aarav ji! Yes, free lockers are available. We also give you a dry bag on the raft.', TIMESTAMP '2026-11-18 03:55:00');
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8003, 7002, 205, 'OPERATOR', 'Wheelchair is arranged at the East Gate. Please carry original ID for all 4 guests.', TIMESTAMP '2026-11-19 12:20:00');
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8004, 7004, 204, 'OPERATOR', 'Thank you for joining us! Hope you enjoyed the sunrise on the ghats.', TIMESTAMP '2025-12-14 09:00:00');
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8005, 7006, 301, 'TRAVELER', 'Hi, is there parking near the meeting point?', TIMESTAMP '2026-11-19 15:30:00');
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8006, 7007, 302, 'TRAVELER', 'Can we add one more person and pay the difference?', TIMESTAMP '2026-11-20 04:10:00');
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8007, 7018, 201, 'OPERATOR', 'Unfortunately this trip has been cancelled due to high water levels on the Ganga. A full refund has been initiated.', TIMESTAMP '2026-11-19 07:32:00');
INSERT INTO coordination_messages (message_id, booking_id, sender_id, sender_role, message_text, sent_at) VALUES
  (8008, 7017, 203, 'OPERATOR', 'Noted on the allergies - we will arrange a female guide and skip the feni tasting for you.', TIMESTAMP '2026-11-19 18:30:00');

-- ---------------------------------------------------------------------
-- Derive booked_seats / FULL status from active bookings
-- ---------------------------------------------------------------------
UPDATE activity_schedules s
   SET booked_seats = (SELECT NVL(SUM(b.participant_count), 0)
                         FROM bookings b
                        WHERE b.schedule_id = s.schedule_id
                          AND b.booking_status IN ('PENDING', 'CONFIRMED', 'COMPLETED'));

UPDATE activity_schedules
   SET schedule_status = 'FULL'
 WHERE schedule_status = 'OPEN'
   AND booked_seats >= max_capacity;

-- ---------------------------------------------------------------------
-- Re-sync identity generators past the explicit seed IDs
-- ---------------------------------------------------------------------
ALTER TABLE users                 MODIFY user_id     GENERATED BY DEFAULT AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE operators             MODIFY operator_id GENERATED BY DEFAULT AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE activities            MODIFY activity_id GENERATED BY DEFAULT AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE activity_schedules    MODIFY schedule_id GENERATED BY DEFAULT AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE bookings              MODIFY booking_id  GENERATED BY DEFAULT AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE payments              MODIFY payment_id  GENERATED BY DEFAULT AS IDENTITY (START WITH LIMIT VALUE);
ALTER TABLE coordination_messages MODIFY message_id  GENERATED BY DEFAULT AS IDENTITY (START WITH LIMIT VALUE);

COMMIT;
