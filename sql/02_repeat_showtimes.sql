/*
 * Give selected indoor movies a second daily showtime without replacing any existing shows.
 * Repeat the first show in each auditorium earlier in the day, with its original running
 * time and a 25-minute turnover before the original show. Only add shows starting at or
 * after 08:30. The R- prefix and existence check make this safe on later launches.
 */

USE movie_ticketing;
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;

WITH first_shows AS (
    SELECT s.show_id, s.movie_id, s.area_id, s.start_time, s.end_time,
           s.base_price, s.sales_open_at,
           ROW_NUMBER() OVER (
               PARTITION BY s.area_id, CAST(s.start_time AS date)
               ORDER BY s.start_time, s.show_id
           ) AS show_number
    FROM dbo.movie_show s
    JOIN dbo.screening_area a ON a.area_id = s.area_id
    JOIN dbo.theater t ON t.theater_id = a.theater_id
    WHERE t.venue_type = 'INDOOR' AND s.show_id LIKE N'S-%' AND s.pair_id = N''
), additional_shows AS (
    SELECT *, DATEADD(MINUTE, -DATEDIFF(MINUTE, start_time, end_time) - 25,
                      start_time) AS earlier_start
    FROM first_shows
    WHERE show_number = 1
)
INSERT INTO dbo.movie_show
    (show_id, movie_id, area_id, start_time, end_time, base_price, pair_id, sales_open_at)
SELECT CONCAT(N'R-', s.show_id), s.movie_id, s.area_id,
       s.earlier_start, DATEADD(MINUTE, -25, s.start_time),
       s.base_price, N'', s.sales_open_at
FROM additional_shows s
WHERE s.earlier_start >= DATEADD(MINUTE, 510, CAST(CAST(s.start_time AS date) AS datetime2))
  AND NOT EXISTS (
      SELECT 1 FROM dbo.movie_show existing
      WHERE existing.show_id = CONCAT(N'R-', s.show_id)
  );

COMMIT TRANSACTION;
GO
