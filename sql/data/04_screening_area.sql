USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.screening_area (area_id, theater_id, display_name, room_format, admission_capacity, pickup_point) VALUES
    (N'A001', N'T001', N'Dolby Cinema', 'DOLBY', 0, N''),
    (N'A002', N'T001', N'RealD 3D', 'THREE_D', 0, N''),
    (N'A003', N'T001', N'Auditorium 7', 'REGULAR', 0, N''),
    (N'A024', N'T011', N'Auditorium 1', 'REGULAR', 0, N''),
    (N'A025', N'T011', N'Auditorium 2 (3D)', 'THREE_D', 0, N''),
    (N'A046', N'T021', N'Theater 1', 'REGULAR', 0, N''),
    (N'A047', N'T021', N'Theater 2', 'REGULAR', 0, N''),
    (N'A055', N'T025', N'Auditorium 1', 'REGULAR', 0, N''),
    (N'A056', N'T025', N'RealD 3D', 'THREE_D', 0, N''),
    (N'A057', N'T025', N'Auditorium 3', 'REGULAR', 0, N''),
    (N'A058', N'T026', N'Main Auditorium', 'THREE_D', 0, N''),
    (N'A077', N'T037', N'Fairbanks Lawn', '', 3000, N'Food truck row by the main gate'),
    (N'A081', N'T040', N'Screen 1', '', 0, N''),
    (N'A082', N'T040', N'Screen 2', '', 0, N'');

COMMIT TRANSACTION;
GO
