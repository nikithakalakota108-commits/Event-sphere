-- EventSphere Sample Demonstration Data (SQLite)
-- Note: User accounts are seeded securely via DatabaseInitializer with PBKDF2 hashes.

INSERT OR IGNORE INTO service_packages (package_name, category, base_price, included_services, default_resources, description) VALUES
('Starter Essentials', 'Basic Package', 1500.00,
 'Venue setup, Standard seating arrangement, Basic PA microphone system, Registration desk',
 'Wireless Microphone Pack:2, Banquet Chairs:100, Registration Kiosk:1',
 'Designed for seminars, workshops, and small corporate meetings requiring reliable core logistics.'),
('Executive Premier', 'Premium Package', 4800.00,
 'Full stage & LED backdrop, Professional A/V & lighting, Gourmet catering coordination, Photography & event branding, Dedicated on-site coordinator',
 'Wireless Microphone Pack:4, 4K Projector & Screen:2, Stage Lighting Rig:1, Banquet Chairs:250, Registration Kiosk:2',
 'All-inclusive flagship coordination package for conferences, galas, and major institutional summits.'),
('Bespoke Custom Suite', 'Custom Package', 2500.00,
 'Modular service selection, Custom floorplan, Tailored vendor bundle, Flexible resource allocation',
 'Wireless Microphone Pack:2, 4K Projector & Screen:1, Registration Kiosk:1',
 'Flexible package allowing organizers to tailor services, equipment, and vendor bundles per event.');

INSERT OR IGNORE INTO venues (venue_name, location, capacity, price, availability_status, description) VALUES
('Grand Meridian Convention Hall', 'Downtown Tech District, Block A', 500, 3200.00, 'Available', 'Flagship plenary auditorium with acoustic paneling, stage rigging, and green rooms.'),
('Horizon Glass Pavilion', 'Lakeside Waterfront Boulevard 14', 220, 2100.00, 'Available', 'Sunlit architectural pavilion ideal for weddings, executive receptions, and product launches.'),
('Nexus Innovation Auditorium', 'University Innovation Campus, Wing C', 180, 1200.00, 'Available', 'Tiered lecture theater equipped with dual projection and livestreaming infrastructure.'),
('Summit Executive Boardroom', 'Financial Plaza, 18th Floor', 45, 750.00, 'Available', 'High-security executive meeting suite with integrated conferencing and breakout lounge.'),
('Emerald Courtyard Gardens', 'Heritage Park Avenue 88', 350, 2600.00, 'Maintenance', 'Open-air landscaped courtyard with marquee support and evening ambient lighting.');

INSERT OR IGNORE INTO vendors (vendor_name, contact_info, category, service_description, price, availability) VALUES
('Savory Craft Catering Co.', 'events@savorycraft.com | +1-555-0142', 'Catering', 'Full-course corporate buffets, plated gala dinners, and artisan coffee breaks.', 2400.00, 'Available'),
('Lumina Frame Studios', 'bookings@luminaframe.io | +1-555-0188', 'Photography', 'Multi-camera event photography, highlight reels, and instant press gallery.', 1350.00, 'Available'),
('Aura Floral & Stage Decor', 'hello@auradecor.com | +1-555-0165', 'Decoration', 'Bespoke stage styling, floral installations, and themed table centerpieces.', 1600.00, 'Available'),
('MetroFleet Shuttle Services', 'dispatch@metrofleet.com | +1-555-0193', 'Transportation', 'VIP executive sedans and guest shuttle coaches between airport and venues.', 950.00, 'Available'),
('PulseWave Audio & Lighting', 'tech@pulsewave.pro | +1-555-0117', 'Audio and Lighting', 'Line-array concert sound, intelligent DMX lighting, and LED wall engineering.', 1850.00, 'Available'),
('ShieldGuard Event Security', 'ops@shieldguard.com | +1-555-0174', 'Other Services', 'Trained event marshals, badge verification, and VIP access control.', 800.00, 'Available');

INSERT OR IGNORE INTO resources (resource_name, resource_type, total_quantity, unit_cost, description) VALUES
('Wireless Microphone Pack', 'Equipment', 16, 45.00, 'Dual-channel UHF handheld & lapel microphone kit'),
('4K Projector & Screen', 'Technology', 6, 180.00, 'High-lumen laser projector with 12ft motorized screen'),
('Stage Lighting Rig', 'Equipment', 4, 320.00, 'DMX-controlled truss wash and spotlight array'),
('Banquet Chairs', 'Furniture', 600, 4.50, 'Cushioned ergonomic event seating'),
('Registration Kiosk', 'Technology', 8, 95.00, 'Check-in tablet stand with badge printer'),
('Event Coordinator Staff', 'Staff', 20, 120.00, 'On-site floor coordinators and hospitality leads'),
('Shuttle Van Fleet', 'Transport', 5, 220.00, '14-passenger executive shuttle vehicle');

INSERT INTO events (event_name, event_type, description, start_date, end_date, start_time, end_time, venue_id, expected_guests, budget, status, organizer_id, package_id, custom_services)
SELECT 'AI & Cloud Architecture Summit 2026', 'Conference', 'Annual flagship technology conference featuring keynotes, technical tracks, and sponsor booths.',
       date('now', 'localtime', '+12 days'), date('now', 'localtime', '+13 days'), '09:00:00', '17:30:00',
       (SELECT venue_id FROM venues WHERE venue_name = 'Grand Meridian Convention Hall' LIMIT 1),
       380, 18500.00, 'Planned', 1,
       (SELECT package_id FROM service_packages WHERE package_name = 'Executive Premier' LIMIT 1),
       'Keynote live streaming, Sponsor expo booths'
WHERE NOT EXISTS (SELECT 1 FROM events WHERE event_name = 'AI & Cloud Architecture Summit 2026');

INSERT INTO events (event_name, event_type, description, start_date, end_date, start_time, end_time, venue_id, expected_guests, budget, status, organizer_id, package_id, custom_services)
SELECT 'Campus Spring Robotics Workshop', 'Workshop', 'Hands-on engineering workshop for final-year undergraduate teams.',
       date('now', 'localtime', '+5 days'), date('now', 'localtime', '+5 days'), '10:00:00', '16:00:00',
       (SELECT venue_id FROM venues WHERE venue_name = 'Nexus Innovation Auditorium' LIMIT 1),
       120, 4200.00, 'In Progress', 1,
       (SELECT package_id FROM service_packages WHERE package_name = 'Starter Essentials' LIMIT 1),
       'Lab power strips, Mentor breakout tables'
WHERE NOT EXISTS (SELECT 1 FROM events WHERE event_name = 'Campus Spring Robotics Workshop');

INSERT INTO events (event_name, event_type, description, start_date, end_date, start_time, end_time, venue_id, expected_guests, budget, status, organizer_id, package_id, custom_services)
SELECT 'Rohan & Meera Waterfront Wedding', 'Wedding', 'Evening ceremony and reception overlooking the lakeside promenade.',
       date('now', 'localtime', '+25 days'), date('now', 'localtime', '+25 days'), '16:30:00', '23:00:00',
       (SELECT venue_id FROM venues WHERE venue_name = 'Horizon Glass Pavilion' LIMIT 1),
       200, 14000.00, 'Planned', 1,
       (SELECT package_id FROM service_packages WHERE package_name = 'Bespoke Custom Suite' LIMIT 1),
       'Floral mandap arch, Acoustic string quartet, Valet parking'
WHERE NOT EXISTS (SELECT 1 FROM events WHERE event_name = 'Rohan & Meera Waterfront Wedding');

INSERT INTO events (event_name, event_type, description, start_date, end_date, start_time, end_time, venue_id, expected_guests, budget, status, organizer_id, package_id, custom_services)
SELECT 'Q3 Enterprise Strategy Retreat', 'Corporate Meeting', 'Quarterly executive leadership alignment and roadmap review.',
       date('now', 'localtime', '-10 days'), date('now', 'localtime', '-10 days'), '08:30:00', '17:00:00',
       (SELECT venue_id FROM venues WHERE venue_name = 'Summit Executive Boardroom' LIMIT 1),
       36, 5400.00, 'Completed', 1,
       (SELECT package_id FROM service_packages WHERE package_name = 'Starter Essentials' LIMIT 1),
       'Executive lunch service, Encrypted video link'
WHERE NOT EXISTS (SELECT 1 FROM events WHERE event_name = 'Q3 Enterprise Strategy Retreat');

INSERT OR IGNORE INTO guests (full_name, email, phone_number, organization, notes) VALUES
('Dr. Ananya Sharma', 'ananya.sharma@techcorp.org', '+1-555-2011', 'CloudScale Labs', 'Keynote speaker - Vegetarian meal'),
('Marcus Vance', 'm.vance@venturegrid.io', '+1-555-2012', 'VentureGrid Partners', 'VIP Investor Pass'),
('Priya Nair', 'priya.nair@unitech.edu', '+1-555-2013', 'UniTech Engineering', 'Workshop Faculty Lead'),
('Daniel Kim', 'daniel.kim@nexai.dev', '+1-555-2014', 'NexAI Systems', 'Panelist'),
('Elena Rostova', 'elena.r@designhub.co', '+1-555-2015', 'DesignHub Studio', 'Press & Media Pass'),
('Arjun Mehta', 'arjun.mehta@finedge.com', '+1-555-2016', 'FinEdge Global', 'Family VIP Table 1');

INSERT OR IGNORE INTO event_guests (event_id, guest_id, invitation_status, rsvp_status, invited_at, responded_at)
SELECT e.event_id, g.guest_id, 'Delivered', 'Confirmed', datetime('now', 'localtime'), datetime('now', 'localtime')
FROM events e JOIN guests g ON g.email IN ('ananya.sharma@techcorp.org', 'm.vance@venturegrid.io', 'daniel.kim@nexai.dev')
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026';

INSERT OR IGNORE INTO event_guests (event_id, guest_id, invitation_status, rsvp_status, invited_at, responded_at)
SELECT e.event_id, g.guest_id, 'Sent', 'Maybe', datetime('now', 'localtime'), NULL
FROM events e JOIN guests g ON g.email = 'elena.r@designhub.co'
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026';

INSERT OR IGNORE INTO event_guests (event_id, guest_id, invitation_status, rsvp_status, invited_at, responded_at)
SELECT e.event_id, g.guest_id, 'Delivered', 'Confirmed', datetime('now', 'localtime'), datetime('now', 'localtime')
FROM events e JOIN guests g ON g.email = 'priya.nair@unitech.edu'
WHERE e.event_name = 'Campus Spring Robotics Workshop';

INSERT OR IGNORE INTO event_guests (event_id, guest_id, invitation_status, rsvp_status, invited_at, responded_at)
SELECT e.event_id, g.guest_id, 'Delivered', 'Confirmed', datetime('now', 'localtime'), datetime('now', 'localtime')
FROM events e JOIN guests g ON g.email = 'arjun.mehta@finedge.com'
WHERE e.event_name = 'Rohan & Meera Waterfront Wedding';

INSERT OR IGNORE INTO event_vendors (event_id, vendor_id, service_notes, agreed_price, assignment_status)
SELECT e.event_id, v.vendor_id, 'Main plenary AV + dual LED walls', 1850.00, 'Confirmed'
FROM events e JOIN vendors v ON v.vendor_name = 'PulseWave Audio & Lighting'
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026';

INSERT OR IGNORE INTO event_vendors (event_id, vendor_id, service_notes, agreed_price, assignment_status)
SELECT e.event_id, v.vendor_id, 'Full-day conference buffet & espresso bar', 2400.00, 'Confirmed'
FROM events e JOIN vendors v ON v.vendor_name = 'Savory Craft Catering Co.'
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026';

INSERT OR IGNORE INTO event_vendors (event_id, vendor_id, service_notes, agreed_price, assignment_status)
SELECT e.event_id, v.vendor_id, 'Floral mandap & lakeside table styling', 1600.00, 'Assigned'
FROM events e JOIN vendors v ON v.vendor_name = 'Aura Floral & Stage Decor'
WHERE e.event_name = 'Rohan & Meera Waterfront Wedding';

INSERT OR IGNORE INTO budgets (event_id, allocated_amount, package_cost, notes)
SELECT event_id, budget, 4800.00, 'Includes Executive Premier package & vendor retainers'
FROM events WHERE event_name = 'AI & Cloud Architecture Summit 2026';

INSERT OR IGNORE INTO budgets (event_id, allocated_amount, package_cost, notes)
SELECT event_id, budget, 1500.00, 'Workshop materials and catering allowance'
FROM events WHERE event_name = 'Campus Spring Robotics Workshop';

INSERT OR IGNORE INTO budgets (event_id, allocated_amount, package_cost, notes)
SELECT event_id, budget, 2500.00, 'Custom reception & floral budget'
FROM events WHERE event_name = 'Rohan & Meera Waterfront Wedding';

INSERT OR IGNORE INTO budgets (event_id, allocated_amount, package_cost, notes)
SELECT event_id, budget, 1500.00, 'Closed quarterly retreat budget'
FROM events WHERE event_name = 'Q3 Enterprise Strategy Retreat';

INSERT INTO expenses (event_id, budget_id, title, category, amount, expense_date, notes)
SELECT e.event_id, b.budget_id, 'Venue Booking Deposit', 'Venue', 1600.00, date('now', 'localtime'), '50% advance payment'
FROM events e JOIN budgets b ON b.event_id = e.event_id
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026'
  AND NOT EXISTS (SELECT 1 FROM expenses WHERE title = 'Venue Booking Deposit' AND event_id = e.event_id);

INSERT INTO expenses (event_id, budget_id, title, category, amount, expense_date, notes)
SELECT e.event_id, b.budget_id, 'AV & LED Rig Retainer', 'Audio and Lighting', 1850.00, date('now', 'localtime'), 'PulseWave confirmed'
FROM events e JOIN budgets b ON b.event_id = e.event_id
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026'
  AND NOT EXISTS (SELECT 1 FROM expenses WHERE title = 'AV & LED Rig Retainer' AND event_id = e.event_id);

INSERT INTO expenses (event_id, budget_id, title, category, amount, expense_date, notes)
SELECT e.event_id, b.budget_id, 'Catering Advance', 'Catering', 1400.00, date('now', 'localtime'), 'Savory Craft deposit'
FROM events e JOIN budgets b ON b.event_id = e.event_id
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026'
  AND NOT EXISTS (SELECT 1 FROM expenses WHERE title = 'Catering Advance' AND event_id = e.event_id);

INSERT INTO expenses (event_id, budget_id, title, category, amount, expense_date, notes)
SELECT e.event_id, b.budget_id, 'Executive Boardroom & Lunch', 'Venue', 2950.00, date('now', 'localtime', '-10 days'), 'Settled final invoice'
FROM events e JOIN budgets b ON b.event_id = e.event_id
WHERE e.event_name = 'Q3 Enterprise Strategy Retreat'
  AND NOT EXISTS (SELECT 1 FROM expenses WHERE title = 'Executive Boardroom & Lunch' AND event_id = e.event_id);

INSERT OR IGNORE INTO event_resources (event_id, resource_id, quantity_allocated, notes)
SELECT e.event_id, r.resource_id, 4, 'Main stage + 2 breakout rooms'
FROM events e JOIN resources r ON r.resource_name = 'Wireless Microphone Pack'
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026';

INSERT OR IGNORE INTO event_resources (event_id, resource_id, quantity_allocated, notes)
SELECT e.event_id, r.resource_id, 2, 'Dual keynote screens'
FROM events e JOIN resources r ON r.resource_name = '4K Projector & Screen'
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026';

INSERT INTO schedules (event_id, task_title, schedule_date, start_time, end_time, venue_id, vendor_id, resource_id, status, notes)
SELECT e.event_id, 'Stage Rigging & Soundcheck', e.start_date, '07:00:00', '08:45:00', e.venue_id,
       (SELECT vendor_id FROM vendors WHERE vendor_name = 'PulseWave Audio & Lighting' LIMIT 1),
       (SELECT resource_id FROM resources WHERE resource_name = 'Stage Lighting Rig' LIMIT 1),
       'Scheduled', 'Pre-doors technical rehearsal'
FROM events e
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026'
  AND NOT EXISTS (SELECT 1 FROM schedules WHERE task_title = 'Stage Rigging & Soundcheck' AND event_id = e.event_id);

INSERT INTO schedules (event_id, task_title, schedule_date, start_time, end_time, venue_id, vendor_id, resource_id, status, notes)
SELECT e.event_id, 'Guest Check-in & Badge Pickup', e.start_date, '08:30:00', '10:00:00', e.venue_id, NULL,
       (SELECT resource_id FROM resources WHERE resource_name = 'Registration Kiosk' LIMIT 1),
       'Scheduled', 'Main lobby registration counters'
FROM events e
WHERE e.event_name = 'AI & Cloud Architecture Summit 2026'
  AND NOT EXISTS (SELECT 1 FROM schedules WHERE task_title = 'Guest Check-in & Badge Pickup' AND event_id = e.event_id);
