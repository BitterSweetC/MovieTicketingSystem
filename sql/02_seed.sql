/*
 * 02_seed.sql
 * Demo data for the Movie Ticketing System. Run after 01_schema.sql.
 * Safe to run again: it deletes all rows first, then inserts everything in one transaction.
 * Show times are relative to the day the script runs (today and the next 6 days),
 * so run it again on another day to move the schedule forward.
 *
 * Demo logins (test accounts for this project only):
 *   user name alice / e-mail alice@example.com  password AliceDemo#2026  (BASIC customer)
 *   user name bob   / e-mail bob@example.com    password BobDemo#2026  (PREFERRED customer)
 * Hashes: PBKDF2WithHmacSHA256, 65536 iterations, 256-bit key, random 16-byte salt,
 * hash and salt stored as Base64. The Java PasswordHasher must use the same settings.
 */

USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

DECLARE @today date = CAST(SYSDATETIME() AS date);
DECLARE @now datetime2(0) = CAST(SYSDATETIME() AS datetime2(0));

BEGIN TRANSACTION;

/* Remove existing rows, children before parents. */
DELETE FROM dbo.menu_item;
DELETE FROM dbo.theater_food_provider;
DELETE FROM dbo.food_provider;
DELETE FROM dbo.service_request;
DELETE FROM dbo.service_category;
DELETE FROM dbo.service;
DELETE FROM dbo.ticket;
DELETE FROM dbo.booking_parking;
DELETE FROM dbo.booking_seat;
DELETE FROM dbo.booking_show;
DELETE FROM dbo.booking;
DELETE FROM dbo.account;
DELETE FROM dbo.customer;
DELETE FROM dbo.movie_show;
DELETE FROM dbo.theater_seat_price;
DELETE FROM dbo.parking_space;
DELETE FROM dbo.seat;
DELETE FROM dbo.screening_area;
DELETE FROM dbo.theater;
DELETE FROM dbo.movie_genre;
DELETE FROM dbo.movie;

/* Movies. Poster files go in src/main/resources/posters/; a missing file shows default.png. */
INSERT INTO dbo.movie (movie_id, title, description, audio_language, age_rating, release_date, end_date, duration_minutes, view_count, poster_file) VALUES
    (N'M001', N'The Lighthouse Code', N'A retired code breaker finds a message hidden in the flashes of an old lighthouse and has three nights to decode it.', N'English', 'PG-13', DATEADD(DAY, -20, @today), DATEADD(DAY, 40, @today), 112, 42, N'M001.jpg'),
    (N'M002', N'Paper Kingdoms', N'Two siblings fold paper animals that come alive at night and must stop them before the whole city turns to paper.', N'English', 'PG', DATEADD(DAY, -35, @today), DATEADD(DAY, 25, @today), 95, 87, N'M002.jpg'),
    (N'M003', N'Orbit of Ash', N'The crew of a mining ship races to restart a dying space station before it falls onto the colony below.', N'English', 'PG-13', DATEADD(DAY, -10, @today), DATEADD(DAY, 50, @today), 128, 65, N'M003.jpg'),
    (N'M004', N'Midnight Diner on Route 9', N'Regulars of an all-night roadside diner help the new cook win back the restaurant from a developer.', N'English', 'PG-13', DATEADD(DAY, -15, @today), DATEADD(DAY, 45, @today), 101, 23, N'M004.jpg'),
    (N'M005', N'Wild Tides', N'A year on a small island where seals, puffins and fishermen share the same rough coastline.', N'English', 'G', DATEADD(DAY, -40, @today), DATEADD(DAY, 20, @today), 88, 12, N'M005.jpg'),
    (N'M006', N'Last Train to Harbor City', N'A train guard must keep the last night train moving when a gang takes over the dining car.', N'English', 'R', DATEADD(DAY, -5, @today), DATEADD(DAY, 55, @today), 105, 51, N'M006.jpg'),
    (N'M007', N'Snowfall Serenade', N'A street pianist and a radio host try to save a small music hall before Christmas Eve.', N'English', 'PG', DATEADD(DAY, 10, @today), DATEADD(DAY, 70, @today), 99, 0, N'M007.jpg');

/* Genres: a movie can have several. */
INSERT INTO dbo.movie_genre (movie_id, genre) VALUES
    (N'M001', N'Mystery'),
    (N'M001', N'Thriller'),
    (N'M002', N'Animation'),
    (N'M002', N'Family'),
    (N'M002', N'Comedy'),
    (N'M003', N'Science Fiction'),
    (N'M003', N'Action'),
    (N'M004', N'Comedy'),
    (N'M004', N'Drama'),
    (N'M005', N'Documentary'),
    (N'M005', N'Family'),
    (N'M006', N'Action'),
    (N'M006', N'Thriller'),
    (N'M007', N'Romance'),
    (N'M007', N'Musical');

/* Theaters: two indoor, one outdoor, one drive-in, in two cities. */
INSERT INTO dbo.theater (theater_id, display_name, city, address, venue_type) VALUES
    (N'T001', N'Harbor Cinema', N'Boston', N'100 Harbor Street', 'INDOOR'),
    (N'T002', N'Riverside Cineplex', N'Cambridge', N'25 River Road', 'INDOOR'),
    (N'T003', N'Common Open-Air Cinema', N'Boston', N'1 Common Lawn', 'OUTDOOR'),
    (N'T004', N'Fresh Pond Drive-In', N'Cambridge', N'400 Fresh Pond Parkway', 'DRIVE_IN');

/* Screening areas. Indoor rooms have a format (B11); outdoor areas have a capacity and a food pickup point. */
INSERT INTO dbo.screening_area (area_id, theater_id, display_name, room_format, admission_capacity, pickup_point) VALUES
    (N'I101', N'T001', N'Auditorium 1', 'REGULAR', 0, N''),
    (N'I103', N'T001', N'Auditorium 3D', 'THREE_D', 0, N''),
    (N'I102', N'T002', N'Dolby Hall', 'DOLBY', 0, N''),
    (N'I104', N'T002', N'Auditorium 2', 'REGULAR', 0, N''),
    (N'O101', N'T003', N'Lawn Screen', '', 50, N'North gate food kiosk'),
    (N'D101', N'T004', N'Lot A', '', 0, N'');

/* Seat surcharges per indoor theater (R02). */
INSERT INTO dbo.theater_seat_price (theater_id, category, surcharge) VALUES
    (N'T001', 'BASIC', 0.00), (N'T001', 'ENHANCED', 5.00), (N'T001', 'LUXURY', 10.00),
    (N'T002', 'BASIC', 0.00), (N'T002', 'ENHANCED', 4.00), (N'T002', 'LUXURY', 8.00);

/* Seats. Every auditorium has its own layout (B04); Dolby Hall has no seat A3.
   Each back row has a wheelchair space with a companion seat next to it. */
INSERT INTO dbo.seat (seat_id, area_id, row_label, column_number, category, accessibility_type) VALUES
    (N'I101-A1', N'I101', N'A', 1, 'LUXURY', ''),
    (N'I101-A2', N'I101', N'A', 2, 'LUXURY', ''),
    (N'I101-A3', N'I101', N'A', 3, 'LUXURY', ''),
    (N'I101-A4', N'I101', N'A', 4, 'LUXURY', ''),
    (N'I101-B1', N'I101', N'B', 1, 'ENHANCED', ''),
    (N'I101-B2', N'I101', N'B', 2, 'ENHANCED', ''),
    (N'I101-B3', N'I101', N'B', 3, 'ENHANCED', ''),
    (N'I101-B4', N'I101', N'B', 4, 'ENHANCED', ''),
    (N'I101-C1', N'I101', N'C', 1, 'BASIC', ''),
    (N'I101-C2', N'I101', N'C', 2, 'BASIC', ''),
    (N'I101-C3', N'I101', N'C', 3, 'BASIC', 'COMPANION'),
    (N'I101-C4', N'I101', N'C', 4, 'BASIC', 'WHEELCHAIR'),
    (N'I103-A1', N'I103', N'A', 1, 'LUXURY', ''),
    (N'I103-A2', N'I103', N'A', 2, 'LUXURY', ''),
    (N'I103-A3', N'I103', N'A', 3, 'LUXURY', ''),
    (N'I103-A4', N'I103', N'A', 4, 'LUXURY', ''),
    (N'I103-B1', N'I103', N'B', 1, 'ENHANCED', ''),
    (N'I103-B2', N'I103', N'B', 2, 'ENHANCED', ''),
    (N'I103-B3', N'I103', N'B', 3, 'ENHANCED', ''),
    (N'I103-B4', N'I103', N'B', 4, 'ENHANCED', ''),
    (N'I103-B5', N'I103', N'B', 5, 'ENHANCED', ''),
    (N'I103-B6', N'I103', N'B', 6, 'ENHANCED', ''),
    (N'I103-C1', N'I103', N'C', 1, 'BASIC', ''),
    (N'I103-C2', N'I103', N'C', 2, 'BASIC', ''),
    (N'I103-C3', N'I103', N'C', 3, 'BASIC', ''),
    (N'I103-C4', N'I103', N'C', 4, 'BASIC', ''),
    (N'I103-C5', N'I103', N'C', 5, 'BASIC', ''),
    (N'I103-C6', N'I103', N'C', 6, 'BASIC', ''),
    (N'I103-D1', N'I103', N'D', 1, 'BASIC', 'WHEELCHAIR'),
    (N'I103-D2', N'I103', N'D', 2, 'BASIC', 'COMPANION'),
    (N'I103-D3', N'I103', N'D', 3, 'BASIC', ''),
    (N'I103-D4', N'I103', N'D', 4, 'BASIC', ''),
    (N'I103-D5', N'I103', N'D', 5, 'BASIC', ''),
    (N'I103-D6', N'I103', N'D', 6, 'BASIC', ''),
    (N'I102-A1', N'I102', N'A', 1, 'LUXURY', ''),
    (N'I102-A2', N'I102', N'A', 2, 'LUXURY', ''),
    (N'I102-B1', N'I102', N'B', 1, 'BASIC', ''),
    (N'I102-B2', N'I102', N'B', 2, 'BASIC', 'COMPANION'),
    (N'I102-B3', N'I102', N'B', 3, 'BASIC', 'WHEELCHAIR'),
    (N'I104-A1', N'I104', N'A', 1, 'ENHANCED', ''),
    (N'I104-A2', N'I104', N'A', 2, 'ENHANCED', ''),
    (N'I104-A3', N'I104', N'A', 3, 'ENHANCED', ''),
    (N'I104-A4', N'I104', N'A', 4, 'ENHANCED', ''),
    (N'I104-A5', N'I104', N'A', 5, 'ENHANCED', ''),
    (N'I104-B1', N'I104', N'B', 1, 'BASIC', ''),
    (N'I104-B2', N'I104', N'B', 2, 'BASIC', ''),
    (N'I104-B3', N'I104', N'B', 3, 'BASIC', ''),
    (N'I104-B4', N'I104', N'B', 4, 'BASIC', ''),
    (N'I104-B5', N'I104', N'B', 5, 'BASIC', ''),
    (N'I104-C1', N'I104', N'C', 1, 'BASIC', ''),
    (N'I104-C2', N'I104', N'C', 2, 'BASIC', ''),
    (N'I104-C3', N'I104', N'C', 3, 'BASIC', ''),
    (N'I104-C4', N'I104', N'C', 4, 'BASIC', 'COMPANION'),
    (N'I104-C5', N'I104', N'C', 5, 'BASIC', 'WHEELCHAIR');

/* Parking spaces of the drive-in lot. */
INSERT INTO dbo.parking_space (space_id, area_id, label) VALUES
    (N'D101-P01', N'D101', N'P01'),
    (N'D101-P02', N'D101', N'P02'),
    (N'D101-P03', N'D101', N'P03'),
    (N'D101-P04', N'D101', N'P04'),
    (N'D101-P05', N'D101', N'P05'),
    (N'D101-P06', N'D101', N'P06'),
    (N'D101-P07', N'D101', N'P07'),
    (N'D101-P08', N'D101', N'P08');

/* Shows for today and the next 6 days. Outdoor and drive-in shows are sold in pairs (R05)
   that share a pair_id. Day-6 shows open early for members (B09): members may book from
   day 5 at 12:00, everyone else from day 6 at 12:00. */
INSERT INTO dbo.movie_show (show_id, movie_id, area_id, start_time, end_time, base_price, pair_id, sales_open_at) VALUES
    (N'S-I101-D0-1500', N'M002', N'I101', DATEADD(MINUTE, 900, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 995, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D0-1800', N'M001', N'I101', DATEADD(MINUTE, 1080, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1192, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D0-2100', N'M006', N'I101', DATEADD(MINUTE, 1260, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1365, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I103-D0-1700', N'M003', N'I103', DATEADD(MINUTE, 1020, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1148, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I103-D0-2000', N'M003', N'I103', DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1328, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I102-D0-1400', N'M004', N'I102', DATEADD(MINUTE, 840, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 941, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I102-D0-1900', N'M002', N'I102', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1235, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I104-D0-1600', N'M005', N'I104', DATEADD(MINUTE, 960, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1048, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-I104-D0-1930', N'M004', N'I104', DATEADD(MINUTE, 1170, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1271, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-O101-D0-1900', N'M005', N'O101', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1228, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 10.00, N'PR-O101-D0', NULL),
    (N'S-O101-D0-2040', N'M006', N'O101', DATEADD(MINUTE, 1240, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1345, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 10.00, N'PR-O101-D0', NULL),
    (N'S-D101-D0-1830', N'M004', N'D101', DATEADD(MINUTE, 1110, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1211, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 15.00, N'PR-D101-D0', NULL),
    (N'S-D101-D0-2030', N'M001', N'D101', DATEADD(MINUTE, 1230, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), DATEADD(MINUTE, 1342, CAST(DATEADD(DAY, 0, @today) AS datetime2(0))), 18.00, N'PR-D101-D0', NULL),
    (N'S-I101-D1-1500', N'M002', N'I101', DATEADD(MINUTE, 900, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 995, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D1-1800', N'M001', N'I101', DATEADD(MINUTE, 1080, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1192, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D1-2100', N'M006', N'I101', DATEADD(MINUTE, 1260, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1365, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I103-D1-1700', N'M003', N'I103', DATEADD(MINUTE, 1020, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1148, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I103-D1-2000', N'M003', N'I103', DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1328, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I102-D1-1400', N'M004', N'I102', DATEADD(MINUTE, 840, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 941, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I102-D1-1900', N'M002', N'I102', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1235, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I104-D1-1600', N'M005', N'I104', DATEADD(MINUTE, 960, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1048, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-I104-D1-1930', N'M004', N'I104', DATEADD(MINUTE, 1170, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1271, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-O101-D1-1900', N'M005', N'O101', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1228, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 10.00, N'PR-O101-D1', NULL),
    (N'S-O101-D1-2040', N'M006', N'O101', DATEADD(MINUTE, 1240, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1345, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 10.00, N'PR-O101-D1', NULL),
    (N'S-D101-D1-1830', N'M004', N'D101', DATEADD(MINUTE, 1110, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1211, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 15.00, N'PR-D101-D1', NULL),
    (N'S-D101-D1-2030', N'M001', N'D101', DATEADD(MINUTE, 1230, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), DATEADD(MINUTE, 1342, CAST(DATEADD(DAY, 1, @today) AS datetime2(0))), 18.00, N'PR-D101-D1', NULL),
    (N'S-I101-D2-1500', N'M002', N'I101', DATEADD(MINUTE, 900, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 995, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D2-1800', N'M001', N'I101', DATEADD(MINUTE, 1080, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1192, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D2-2100', N'M006', N'I101', DATEADD(MINUTE, 1260, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1365, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I103-D2-1700', N'M003', N'I103', DATEADD(MINUTE, 1020, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1148, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I103-D2-2000', N'M003', N'I103', DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1328, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I102-D2-1400', N'M004', N'I102', DATEADD(MINUTE, 840, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 941, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I102-D2-1900', N'M002', N'I102', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1235, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I104-D2-1600', N'M005', N'I104', DATEADD(MINUTE, 960, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1048, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-I104-D2-1930', N'M004', N'I104', DATEADD(MINUTE, 1170, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1271, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-O101-D2-1900', N'M005', N'O101', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1228, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 10.00, N'PR-O101-D2', NULL),
    (N'S-O101-D2-2040', N'M006', N'O101', DATEADD(MINUTE, 1240, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1345, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 10.00, N'PR-O101-D2', NULL),
    (N'S-D101-D2-1830', N'M004', N'D101', DATEADD(MINUTE, 1110, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1211, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 15.00, N'PR-D101-D2', NULL),
    (N'S-D101-D2-2030', N'M001', N'D101', DATEADD(MINUTE, 1230, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), DATEADD(MINUTE, 1342, CAST(DATEADD(DAY, 2, @today) AS datetime2(0))), 18.00, N'PR-D101-D2', NULL),
    (N'S-I101-D3-1500', N'M002', N'I101', DATEADD(MINUTE, 900, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 995, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D3-1800', N'M001', N'I101', DATEADD(MINUTE, 1080, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1192, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D3-2100', N'M006', N'I101', DATEADD(MINUTE, 1260, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1365, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I103-D3-1700', N'M003', N'I103', DATEADD(MINUTE, 1020, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1148, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I103-D3-2000', N'M003', N'I103', DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1328, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I102-D3-1400', N'M004', N'I102', DATEADD(MINUTE, 840, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 941, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I102-D3-1900', N'M002', N'I102', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1235, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I104-D3-1600', N'M005', N'I104', DATEADD(MINUTE, 960, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1048, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-I104-D3-1930', N'M004', N'I104', DATEADD(MINUTE, 1170, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1271, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-O101-D3-1900', N'M005', N'O101', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1228, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 10.00, N'PR-O101-D3', NULL),
    (N'S-O101-D3-2040', N'M006', N'O101', DATEADD(MINUTE, 1240, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1345, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 10.00, N'PR-O101-D3', NULL),
    (N'S-D101-D3-1830', N'M004', N'D101', DATEADD(MINUTE, 1110, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1211, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 15.00, N'PR-D101-D3', NULL),
    (N'S-D101-D3-2030', N'M001', N'D101', DATEADD(MINUTE, 1230, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), DATEADD(MINUTE, 1342, CAST(DATEADD(DAY, 3, @today) AS datetime2(0))), 18.00, N'PR-D101-D3', NULL),
    (N'S-I101-D4-1500', N'M002', N'I101', DATEADD(MINUTE, 900, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 995, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D4-1800', N'M001', N'I101', DATEADD(MINUTE, 1080, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1192, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D4-2100', N'M006', N'I101', DATEADD(MINUTE, 1260, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1365, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I103-D4-1700', N'M003', N'I103', DATEADD(MINUTE, 1020, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1148, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I103-D4-2000', N'M003', N'I103', DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1328, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I102-D4-1400', N'M004', N'I102', DATEADD(MINUTE, 840, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 941, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I102-D4-1900', N'M002', N'I102', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1235, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I104-D4-1600', N'M005', N'I104', DATEADD(MINUTE, 960, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1048, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-I104-D4-1930', N'M004', N'I104', DATEADD(MINUTE, 1170, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1271, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-O101-D4-1900', N'M005', N'O101', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1228, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 10.00, N'PR-O101-D4', NULL),
    (N'S-O101-D4-2040', N'M006', N'O101', DATEADD(MINUTE, 1240, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1345, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 10.00, N'PR-O101-D4', NULL),
    (N'S-D101-D4-1830', N'M004', N'D101', DATEADD(MINUTE, 1110, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1211, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 15.00, N'PR-D101-D4', NULL),
    (N'S-D101-D4-2030', N'M001', N'D101', DATEADD(MINUTE, 1230, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), DATEADD(MINUTE, 1342, CAST(DATEADD(DAY, 4, @today) AS datetime2(0))), 18.00, N'PR-D101-D4', NULL),
    (N'S-I101-D5-1500', N'M002', N'I101', DATEADD(MINUTE, 900, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 995, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D5-1800', N'M001', N'I101', DATEADD(MINUTE, 1080, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1192, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I101-D5-2100', N'M006', N'I101', DATEADD(MINUTE, 1260, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1365, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 12.00, N'', NULL),
    (N'S-I103-D5-1700', N'M003', N'I103', DATEADD(MINUTE, 1020, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1148, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I103-D5-2000', N'M003', N'I103', DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1328, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 16.00, N'', NULL),
    (N'S-I102-D5-1400', N'M004', N'I102', DATEADD(MINUTE, 840, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 941, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I102-D5-1900', N'M002', N'I102', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1235, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 15.00, N'', NULL),
    (N'S-I104-D5-1600', N'M005', N'I104', DATEADD(MINUTE, 960, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1048, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-I104-D5-1930', N'M004', N'I104', DATEADD(MINUTE, 1170, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1271, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 11.00, N'', NULL),
    (N'S-O101-D5-1900', N'M005', N'O101', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1228, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 10.00, N'PR-O101-D5', NULL),
    (N'S-O101-D5-2040', N'M006', N'O101', DATEADD(MINUTE, 1240, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1345, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 10.00, N'PR-O101-D5', NULL),
    (N'S-D101-D5-1830', N'M004', N'D101', DATEADD(MINUTE, 1110, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1211, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 15.00, N'PR-D101-D5', NULL),
    (N'S-D101-D5-2030', N'M001', N'D101', DATEADD(MINUTE, 1230, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), DATEADD(MINUTE, 1342, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))), 18.00, N'PR-D101-D5', NULL),
    (N'S-I101-D6-1500', N'M002', N'I101', DATEADD(MINUTE, 900, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 995, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 12.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I101-D6-1800', N'M001', N'I101', DATEADD(MINUTE, 1080, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1192, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 12.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I101-D6-2100', N'M006', N'I101', DATEADD(MINUTE, 1260, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1365, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 12.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I103-D6-1700', N'M003', N'I103', DATEADD(MINUTE, 1020, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1148, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 16.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I103-D6-2000', N'M003', N'I103', DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1328, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 16.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I102-D6-1400', N'M004', N'I102', DATEADD(MINUTE, 840, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 941, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 15.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I102-D6-1900', N'M002', N'I102', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1235, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 15.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I104-D6-1600', N'M005', N'I104', DATEADD(MINUTE, 960, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1048, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 11.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-I104-D6-1930', N'M004', N'I104', DATEADD(MINUTE, 1170, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1271, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 11.00, N'', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-O101-D6-1900', N'M005', N'O101', DATEADD(MINUTE, 1140, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1228, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 10.00, N'PR-O101-D6', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-O101-D6-2040', N'M006', N'O101', DATEADD(MINUTE, 1240, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1345, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 10.00, N'PR-O101-D6', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-D101-D6-1830', N'M004', N'D101', DATEADD(MINUTE, 1110, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1211, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 15.00, N'PR-D101-D6', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0)))),
    (N'S-D101-D6-2030', N'M001', N'D101', DATEADD(MINUTE, 1230, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), DATEADD(MINUTE, 1342, CAST(DATEADD(DAY, 6, @today) AS datetime2(0))), 18.00, N'PR-D101-D6', DATEADD(HOUR, 12, CAST(DATEADD(DAY, 5, @today) AS datetime2(0))));

/* Customers: Alice is BASIC, Bob paid the 40.00 upgrade and is PREFERRED. */
INSERT INTO dbo.customer (customer_id, full_name, email, member_level, upgraded_at, upgrade_payment_reference) VALUES
    (N'C001', N'Alice Chen', N'alice@example.com', 0, NULL, N''),
    (N'C002', N'Bob Rivera', N'bob@example.com', 1, DATEADD(DAY, -30, @now), N'PAY-DEMO-UPGRADE-001');

/* Accounts: demo passwords are listed in the header comment. */
INSERT INTO dbo.account (account_id, customer_id, user_name, password_hash, password_salt, created_at) VALUES
    (N'A001', N'C001', N'alice', 'cVWYWNYBwr9H7npfyNp0BY9EfHnOygTrCY9T0aP6vqE=', 'c/U9L6+IaZCHyTebBWU/KA==', DATEADD(DAY, -60, @now)),
    (N'A002', N'C002', N'bob', 'yD5AVZjN7G0AxtcQZPc4mz640B8p7WKpefI9ZfXonjk=', '5nQ+4JVFDjrNYg0yNqr8LA==', DATEADD(DAY, -60, @now));

/* A paid booking by Alice for today's 18:00 show in Auditorium 1, so seats A2, B3 and C1
   show as taken (the seat map example in the plan). Each seat keeps the price it was sold at:
   A2 LUXURY 12 + 10 = 22, B3 ENHANCED 12 + 5 = 17, C1 BASIC 12 + 0 = 12; total 51.
   Paid 2 minutes after it was created; confirmation code K7Q2MX9A. */
INSERT INTO dbo.booking (booking_id, confirmation_code, customer_id, current_status, admission_count, total_price, created_at, expires_at, paid_at, cancelled_at, payment_reference, refund_reference) VALUES
    (N'BK-DEMO-0001', 'K7Q2MX9A', N'C001', 'CONFIRMED', 0, 51.00, DATEADD(DAY, -1, @now), DATEADD(MINUTE, 10, DATEADD(DAY, -1, @now)),
     DATEADD(MINUTE, 2, DATEADD(DAY, -1, @now)), NULL, N'PAY-DEMO-0001', N'');
INSERT INTO dbo.booking_show (booking_id, show_id) VALUES
    (N'BK-DEMO-0001', N'S-I101-D0-1800');
INSERT INTO dbo.booking_seat (booking_id, seat_id, unit_price) VALUES
    (N'BK-DEMO-0001', N'I101-A2', 22.00), (N'BK-DEMO-0001', N'I101-B3', 17.00), (N'BK-DEMO-0001', N'I101-C1', 12.00);
INSERT INTO dbo.ticket (ticket_id, booking_id, seat_id, space_id, issued_at) VALUES
    (N'TK-DEMO-0001', N'BK-DEMO-0001', N'I101-A2', NULL, DATEADD(MINUTE, 2, DATEADD(DAY, -1, @now))),
    (N'TK-DEMO-0002', N'BK-DEMO-0001', N'I101-B3', NULL, DATEADD(MINUTE, 2, DATEADD(DAY, -1, @now))),
    (N'TK-DEMO-0003', N'BK-DEMO-0001', N'I101-C1', NULL, DATEADD(MINUTE, 2, DATEADD(DAY, -1, @now)));

/* Services: three seat services for LUXURY tickets, three membership services. */
INSERT INTO dbo.service (service_id, display_name, description, eligibility_type, is_once_per_ticket) VALUES
    (N'SV001', N'First Class Service', N'A host brings a welcome kit (blanket, pillow) and one free drink to your seat.', 'SEAT_SERVICE', 1),
    (N'SV002', N'Seat Delivery', N'Food from the concession stand brought to your seat at normal prices.', 'SEAT_SERVICE', 0),
    (N'SV003', N'Call Attendant', N'Staff come to your seat for a refill, cleanup or help.', 'SEAT_SERVICE', 0),
    (N'SV004', N'Free Cancellation', N'Cancel a paid booking before the show and get the full price back.', 'MEMBERSHIP_SERVICE', 0),
    (N'SV005', N'Member Food Discount', N'5% off every food order.', 'MEMBERSHIP_SERVICE', 0),
    (N'SV006', N'Early Booking', N'Book selected shows 24 hours before other customers.', 'MEMBERSHIP_SERVICE', 0);
INSERT INTO dbo.service_category (service_id, category) VALUES
    (N'SV001', 'LUXURY'), (N'SV002', 'LUXURY'), (N'SV003', 'LUXURY');

/* Food providers: indoor and drive-in theaters have a concession stand, the outdoor theater
   only delivery. Harbor Cinema has both a stand and the delivery service (B05). */
INSERT INTO dbo.food_provider (provider_id, fulfillment_type, display_name, location) VALUES
    (N'FP001', 'CONCESSION', N'Harbor Snack Bar', N'Main lobby, ground floor'),
    (N'FP002', 'CONCESSION', N'Riverside Concessions', N'Lobby next to the ticket desk'),
    (N'FP003', 'DELIVERY', N'Campus Eats Delivery', N''),
    (N'FP004', 'CONCESSION', N'Drive-In Snack Shack', N'Next to the screen tower');
INSERT INTO dbo.theater_food_provider (theater_id, provider_id) VALUES
    (N'T001', N'FP001'), (N'T001', N'FP003'),
    (N'T002', N'FP002'),
    (N'T003', N'FP003'),
    (N'T004', N'FP004');
INSERT INTO dbo.menu_item (provider_id, item_name, price) VALUES
    (N'FP001', N'Popcorn (large)', 8.50), (N'FP001', N'Nachos', 7.00), (N'FP001', N'Soda', 4.50), (N'FP001', N'Hot dog', 6.00),
    (N'FP002', N'Popcorn (medium)', 7.00), (N'FP002', N'Pretzel', 5.50), (N'FP002', N'Bottled water', 3.00),
    (N'FP003', N'Pizza slice', 5.00), (N'FP003', N'Burger', 9.50), (N'FP003', N'Lemonade', 4.00),
    (N'FP004', N'Popcorn bucket', 9.00), (N'FP004', N'Cheeseburger', 8.00), (N'FP004', N'Milkshake', 6.50);

COMMIT TRANSACTION;
GO
