-- WAYON Seed Data (Idempotent demo reference data — never overwrites user accounts)

-- 1. Seven Vehicle Categories
INSERT IGNORE INTO vehicle_categories
(code, display_name, description, capacity, eta_minutes, base_fare, per_km_rate, per_min_rate, platform_fee, tax_rate_pct, minimum_fare, sort_order, active)
VALUES
('BIKE', 'Bike', 'Quick two-wheeler rides for solo city commutes', 1, 3, 20.00, 7.00, 0.75, 5.00, 5.00, 30.00, 1, 1),
('AUTO', 'Auto', 'Convenient three-wheeler rickshaw for short hops', 3, 4, 30.00, 11.00, 1.00, 6.00, 5.00, 40.00, 2, 1),
('MINI', 'Mini', 'Compact AC hatchback ideal for daily city travel', 4, 4, 45.00, 13.50, 1.25, 10.00, 5.00, 65.00, 3, 1),
('SEDAN', 'Sedan', 'Comfortable mid-size sedan with generous boot space', 4, 5, 60.00, 16.00, 1.50, 12.00, 5.00, 85.00, 4, 1),
('SUV', 'SUV', 'Spacious SUV built for groups and highway comfort', 6, 6, 85.00, 20.00, 1.80, 15.00, 5.00, 120.00, 5, 1),
('XL', 'XL', 'Extra-large MPV for family trips and airport luggage', 7, 7, 100.00, 22.50, 2.00, 18.00, 5.00, 145.00, 6, 1),
('PRIME', 'Prime', 'Executive business sedan with top-rated chauffeurs', 4, 5, 120.00, 26.00, 2.25, 20.00, 5.00, 170.00, 7, 1);

-- 2. Bengaluru Locations
INSERT IGNORE INTO locations (name, area, city, latitude, longitude, is_popular, active) VALUES
('Majestic', 'Kempegowda Bus Station', 'Bengaluru', 12.976700, 77.571300, 1, 1),
('MG Road', 'Central Business District', 'Bengaluru', 12.975600, 77.606600, 1, 1),
('Indiranagar', '100 Feet Road', 'Bengaluru', 12.978400, 77.640800, 1, 1),
('Whitefield', 'ITPL Main Road', 'Bengaluru', 12.969800, 77.749900, 1, 1),
('Electronic City', 'Phase 1 Tech Hub', 'Bengaluru', 12.839900, 77.677000, 1, 1),
('Koramangala', '4th Block / Sony Signal', 'Bengaluru', 12.935200, 77.624500, 1, 1),
('Hebbal', 'Hebbal Flyover Junction', 'Bengaluru', 13.035800, 77.597000, 1, 1),
('Yeshwanthpur', 'Yeshwanthpur Junction', 'Bengaluru', 13.025000, 77.534000, 1, 1),
('Kempegowda International Airport', 'Devanahalli Terminal', 'Bengaluru', 13.198600, 77.706600, 1, 1),
('Bengaluru City Railway Station', 'KSR Bengaluru', 'Bengaluru', 12.978100, 77.569500, 1, 1),
('Jayanagar', '4th Block Shopping Complex', 'Bengaluru', 12.929900, 77.583800, 1, 1),
('HSR Layout', '27th Main Road', 'Bengaluru', 12.912100, 77.644600, 1, 1);

-- 3. Demo Drivers (21 drivers: 3 per category across all 7 categories)
INSERT IGNORE INTO drivers (id, full_name, phone, rating, total_trips, status) VALUES
(1, 'Raghavendra Rao', '+91 98450 11001', 4.86, 412, 'AVAILABLE'),
(2, 'Karthik Gowda', '+91 98450 11002', 4.79, 289, 'AVAILABLE'),
(3, 'Manjunath K', '+91 98450 11003', 4.91, 530, 'AVAILABLE'),
(4, 'Suresh Babu', '+91 98450 11004', 4.82, 620, 'AVAILABLE'),
(5, 'Venkatesh Murthy', '+91 98450 11005', 4.75, 345, 'AVAILABLE'),
(6, 'Prakash Shetty', '+91 98450 11006', 4.88, 490, 'AVAILABLE'),
(7, 'Arun Kumar N', '+91 98450 11007', 4.90, 710, 'AVAILABLE'),
(8, 'Deepak Sharma', '+91 98450 11008', 4.84, 388, 'AVAILABLE'),
(9, 'Harish Kulkarni', '+91 98450 11009', 4.77, 265, 'AVAILABLE'),
(10, 'Mahesh Hegde', '+91 98450 11010', 4.93, 845, 'AVAILABLE'),
(11, 'Naveen Raj', '+91 98450 11011', 4.87, 512, 'AVAILABLE'),
(12, 'Santosh Naik', '+91 98450 11012', 4.81, 310, 'AVAILABLE'),
(13, 'Vikram Desai', '+91 98450 11013', 4.92, 604, 'AVAILABLE'),
(14, 'Girish Pai', '+91 98450 11014', 4.85, 430, 'AVAILABLE'),
(15, 'Chetan Urs', '+91 98450 11015', 4.89, 398, 'AVAILABLE'),
(16, 'Ramesh Bhat', '+91 98450 11016', 4.94, 725, 'AVAILABLE'),
(17, 'Lokesh Verma', '+91 98450 11017', 4.83, 276, 'AVAILABLE'),
(18, 'Sunil Joshi', '+91 98450 11018', 4.88, 519, 'AVAILABLE'),
(19, 'Anand Deshpande', '+91 98450 11019', 4.96, 910, 'AVAILABLE'),
(20, 'Siddharth Menon', '+91 98450 11020', 4.95, 840, 'AVAILABLE'),
(21, 'Prashanth Iyengar', '+91 98450 11021', 4.97, 1020, 'AVAILABLE');

-- 4. Demo Vehicles mapped to categories & drivers
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 1, 1, id, 'Honda Activa 6G', 'KA-01-EQ-4101', 'Pearl White', 2024 FROM vehicle_categories WHERE code = 'BIKE';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 2, 2, id, 'TVS Jupiter 125', 'KA-03-HY-2204', 'Matte Grey', 2023 FROM vehicle_categories WHERE code = 'BIKE';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 3, 3, id, 'Ather 450X EV', 'KA-05-EV-8809', 'Space Grey', 2025 FROM vehicle_categories WHERE code = 'BIKE';

INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 4, 4, id, 'Bajaj RE Compact', 'KA-02-AA-3412', 'Yellow-Green', 2023 FROM vehicle_categories WHERE code = 'AUTO';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 5, 5, id, 'Piaggio Ape City', 'KA-04-AC-7719', 'Yellow-Black', 2024 FROM vehicle_categories WHERE code = 'AUTO';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 6, 6, id, 'Mahindra Treo EV', 'KA-01-EV-1920', 'Electric Blue', 2025 FROM vehicle_categories WHERE code = 'AUTO';

INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 7, 7, id, 'Maruti Suzuki Swift', 'KA-01-MJ-5521', 'Silky Silver', 2024 FROM vehicle_categories WHERE code = 'MINI';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 8, 8, id, 'Hyundai Grand i10 Nios', 'KA-03-NC-6310', 'Polar White', 2024 FROM vehicle_categories WHERE code = 'MINI';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 9, 9, id, 'Tata Tiago EV', 'KA-05-ET-4082', 'Daytona Grey', 2025 FROM vehicle_categories WHERE code = 'MINI';

INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 10, 10, id, 'Maruti Suzuki Dzire', 'KA-01-SD-9012', 'Oxford White', 2024 FROM vehicle_categories WHERE code = 'SEDAN';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 11, 11, id, 'Honda Amaze', 'KA-02-SD-3348', 'Meteoroid Grey', 2024 FROM vehicle_categories WHERE code = 'SEDAN';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 12, 12, id, 'Hyundai Aura', 'KA-04-SD-7821', 'Starry Night', 2023 FROM vehicle_categories WHERE code = 'SEDAN';

INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 13, 13, id, 'Maruti Suzuki Ertiga', 'KA-01-SV-6104', 'Pearl Arctic', 2024 FROM vehicle_categories WHERE code = 'SUV';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 14, 14, id, 'Toyota Rumion', 'KA-03-SV-8490', 'Spunky Silver', 2025 FROM vehicle_categories WHERE code = 'SUV';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 15, 15, id, 'Kia Carens', 'KA-05-SV-2951', 'Gravity Grey', 2024 FROM vehicle_categories WHERE code = 'SUV';

INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 16, 16, id, 'Toyota Innova Crysta', 'KA-01-XL-1199', 'Super White', 2024 FROM vehicle_categories WHERE code = 'XL';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 17, 17, id, 'Toyota Innova Hycross', 'KA-03-XL-5040', 'Silver Metallic', 2025 FROM vehicle_categories WHERE code = 'XL';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 18, 18, id, 'Mahindra Marazzo', 'KA-04-XL-6722', 'Shimmering Silver', 2023 FROM vehicle_categories WHERE code = 'XL';

INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 19, 19, id, 'Honda City e:HEV', 'KA-01-PR-0071', 'Platinum White', 2025 FROM vehicle_categories WHERE code = 'PRIME';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 20, 20, id, 'Skoda Slavia', 'KA-03-PR-0412', 'Carbon Steel', 2024 FROM vehicle_categories WHERE code = 'PRIME';
INSERT IGNORE INTO vehicles (id, driver_id, category_id, model, registration_number, color, model_year)
SELECT 21, 21, id, 'Hyundai Verna', 'KA-05-PR-0899', 'Atlas White', 2025 FROM vehicle_categories WHERE code = 'PRIME';

-- 5. Demo Promotional Codes
INSERT IGNORE INTO promo_codes
(code, description, discount_type, discount_value, max_discount, min_booking_amount, usage_limit_per_user, total_usage_limit, times_used, expires_at, active)
VALUES
('WAYON10', '10% off on city rides up to Rs 75', 'PERCENTAGE', 10.00, 75.00, 60.00, 5, 10000, 0, '2028-12-31 23:59:59', 1),
('FIRST20', '20% off for new riders up to Rs 120', 'PERCENTAGE', 20.00, 120.00, 80.00, 2, 10000, 0, '2028-12-31 23:59:59', 1),
('RIDE50', 'Flat Rs 50 off on rides Rs 150 and above', 'FLAT', 50.00, 50.00, 150.00, 3, 10000, 0, '2028-12-31 23:59:59', 1),
('AIRPORT100', 'Flat Rs 100 off on airport & XL rides Rs 400+', 'FLAT', 100.00, 100.00, 400.00, 2, 5000, 0, '2028-12-31 23:59:59', 1);
