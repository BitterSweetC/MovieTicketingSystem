/*
 * Seat maps show a seat as taken only when a booking holds it. So that indoor shows are not
 * empty, the box office (customer C000, which has no login) buys about a tenth of each show's
 * standard seats, at least 2 and at most 16. Each purchase is a paid booking of 1 to 4
 * neighboring seats in one row, with one ticket per seat, priced like any other booking:
 * the show's price plus the theater's surcharge for the seat category. Wheelchair spaces and
 * companion seats stay free.
 * Only shows from today to 6 days ahead get these bookings, if they have not started and are
 * on sale to everyone; for an early-booking show that is 24 hours after members can book.
 * The program runs this file on every launch. A show that already has box-office bookings is
 * skipped, so a later launch only adds bookings for the days and shows that came on sale since.
 * The first run takes several seconds; selling the whole month at once took over 30 seconds
 * and added about 900,000 rows.
 */

USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

DECLARE @now datetime2(0) = CAST(SYSDATETIME() AS datetime2(0));
-- Midnight after the sixth day from today.
DECLARE @window_end datetime2(0) = DATEADD(DAY, 7, CAST(CAST(@now AS date) AS datetime2(0)));

BEGIN TRANSACTION;

IF NOT EXISTS (SELECT 1 FROM dbo.customer WHERE customer_id = N'C000')
    INSERT INTO dbo.customer (customer_id, full_name, email, member_level, upgraded_at, upgrade_payment_reference)
    VALUES (N'C000', N'Box Office', N'box.office@example.com', 0, NULL, N'');

DROP TABLE IF EXISTS #open_show;
DROP TABLE IF EXISTS #held;
DROP TABLE IF EXISTS #free_seat;
DROP TABLE IF EXISTS #picked;
DROP TABLE IF EXISTS #new_booking;

-- Each step is kept in a temp table: as one query, SQL Server worked out the seat list twice.

-- Indoor shows in the window that are on sale to everyone and have no box-office bookings yet.
-- The 10 minutes leave time to pay for a booking made the moment sales open.
SELECT s.show_id, s.area_id, s.base_price, a.theater_id,
       DATEADD(HOUR, 24, s.sales_open_at) AS on_sale_from
INTO #open_show
FROM dbo.movie_show s
JOIN dbo.screening_area a ON a.area_id = s.area_id
JOIN dbo.theater t ON t.theater_id = a.theater_id
WHERE t.venue_type = 'INDOOR'
  AND s.start_time > @now
  AND s.start_time < @window_end
  AND (s.sales_open_at IS NULL OR DATEADD(HOUR, 24, s.sales_open_at) <= DATEADD(MINUTE, -10, @now))
  AND NOT EXISTS (
      SELECT 1 FROM dbo.booking_show bs
      JOIN dbo.booking b ON b.booking_id = bs.booking_id
      WHERE bs.show_id = s.show_id AND b.customer_id = N'C000'
  );

-- Seats that an active booking already holds in those shows.
SELECT DISTINCT bsh.show_id, bs.seat_id
INTO #held
FROM #open_show o
JOIN dbo.booking_show bsh ON bsh.show_id = o.show_id
JOIN dbo.booking b ON b.booking_id = bsh.booking_id
JOIN dbo.booking_seat bs ON bs.booking_id = b.booking_id
WHERE b.current_status = 'CONFIRMED' OR (b.current_status = 'RESERVED' AND b.expires_at > @now);

-- Free standard seats. Each row of a show is cut into groups of neighboring seats, and a group
-- is one booking, so the booking id names the show, row and group. The group size is picked
-- per show and row from a hash: 2 in 4 rows of 9, 3 or 4 in 2 rows each, 1 in one row. Rows
-- of single seats hold the most groups, so about half the bookings end up being pairs.
SELECT o.show_id, o.base_price, o.theater_id, o.on_sale_from, st.seat_id, st.category,
       CONCAT(N'BK-', o.show_id, N'-', st.row_label, N'-', (st.column_number - 1) / g.group_size) AS booking_id
INTO #free_seat
FROM #open_show o
JOIN dbo.seat st ON st.area_id = o.area_id
CROSS APPLY (
    SELECT CASE CAST(CAST(HASHBYTES('MD5', CONCAT(o.show_id, N'|', st.row_label)) AS binary(2)) AS int) % 9
               WHEN 0 THEN 1
               WHEN 5 THEN 3
               WHEN 6 THEN 3
               WHEN 7 THEN 4
               WHEN 8 THEN 4
               ELSE 2
           END AS group_size
) g
WHERE st.accessibility_type = ''
  AND NOT EXISTS (SELECT 1 FROM #held h WHERE h.show_id = o.show_id AND h.seat_id = st.seat_id);

-- Whole groups are sold in a fixed shuffled order per show until a tenth of its free standard
-- seats (2 to 16) are sold, so the last group can pass that by up to 3 seats.
WITH ranked_group AS (
    SELECT booking_id, show_id, COUNT(*) AS seat_count,
           SUM(COUNT(*)) OVER (PARTITION BY show_id) AS free_count,
           SUM(COUNT(*)) OVER (PARTITION BY show_id
                               ORDER BY HASHBYTES('MD5', booking_id), booking_id
                               ROWS UNBOUNDED PRECEDING) AS seats_through
    FROM #free_seat
    GROUP BY booking_id, show_id
)
SELECT f.booking_id, f.show_id, f.seat_id, f.on_sale_from,
       f.base_price + COALESCE(p.surcharge, 0) AS unit_price
INTO #picked
FROM ranked_group r
JOIN #free_seat f ON f.booking_id = r.booking_id
LEFT JOIN dbo.theater_seat_price p ON p.theater_id = f.theater_id AND p.category = f.category
WHERE r.seats_through - r.seat_count < CASE WHEN r.free_count / 10 < 2 THEN 2
                                            WHEN r.free_count / 10 > 16 THEN 16
                                            ELSE r.free_count / 10 END;

-- Confirmation codes are B plus a 7-digit number, counting on from the box office's last code.
DECLARE @last_code int = (
    SELECT COALESCE(MAX(TRY_CAST(SUBSTRING(confirmation_code, 2, 7) AS int)), 0)
    FROM dbo.booking
    WHERE customer_id = N'C000' AND confirmation_code LIKE 'B[0-9][0-9][0-9][0-9][0-9][0-9][0-9]'
);

WITH booking_total AS (
    SELECT booking_id, show_id, on_sale_from, SUM(unit_price) AS total_price
    FROM #picked
    GROUP BY booking_id, show_id, on_sale_from
)
SELECT t.booking_id, t.show_id, t.total_price,
       CONCAT('B', RIGHT(CONCAT('0000000', @last_code + ROW_NUMBER() OVER (ORDER BY t.booking_id)), 7))
           AS confirmation_code,
       CASE WHEN bought.at_time < t.on_sale_from THEN t.on_sale_from ELSE bought.at_time END AS created_at
INTO #new_booking
FROM booking_total t
-- Bought between 10 minutes and 3 days ago, but not before the show went on sale to everyone.
CROSS APPLY (
    SELECT DATEADD(MINUTE, -10 - CAST(CAST(HASHBYTES('MD5', t.booking_id) AS binary(2)) AS int) % 4320, @now)
        AS at_time
) bought;

-- Paid 2 minutes after booking, within the 10-minute hold; tickets are issued on payment.
INSERT INTO dbo.booking (booking_id, confirmation_code, customer_id, current_status, admission_count,
                         total_price, created_at, expires_at, paid_at, cancelled_at, payment_reference,
                         refund_reference)
SELECT booking_id, confirmation_code, N'C000', 'CONFIRMED', 0,
       total_price, created_at, DATEADD(MINUTE, 10, created_at), DATEADD(MINUTE, 2, created_at), NULL,
       CONCAT(N'PAY-', confirmation_code), N''
FROM #new_booking;

INSERT INTO dbo.booking_show (booking_id, show_id)
SELECT booking_id, show_id FROM #new_booking;

INSERT INTO dbo.booking_seat (booking_id, seat_id, unit_price)
SELECT booking_id, seat_id, unit_price FROM #picked;

INSERT INTO dbo.ticket (ticket_id, booking_id, seat_id, space_id, issued_at)
SELECT CONCAT(N'TK-', p.show_id, N'-', p.seat_id), p.booking_id, p.seat_id, NULL, DATEADD(MINUTE, 2, b.created_at)
FROM #picked p
JOIN #new_booking b ON b.booking_id = p.booking_id;

DROP TABLE #open_show;
DROP TABLE #held;
DROP TABLE #free_seat;
DROP TABLE #picked;
DROP TABLE #new_booking;

COMMIT TRANSACTION;
GO
