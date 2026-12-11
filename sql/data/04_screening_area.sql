USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.screening_area (area_id, theater_id, display_name, room_format, admission_capacity, pickup_point) VALUES
    (N'A001', N'T001', N'Dolby Cinema', 'DOLBY', 0, N''),
    (N'A002', N'T001', N'RealD 3D', 'THREE_D', 0, N''),
    (N'A003', N'T001', N'Auditorium 7', 'REGULAR', 0, N''),
    (N'A004', N'T002', N'Auditorium 1', 'REGULAR', 0, N''),
    (N'A005', N'T002', N'Auditorium 2 (3D)', 'THREE_D', 0, N''),
    (N'A006', N'T003', N'Theater 1', 'REGULAR', 0, N''),
    (N'A007', N'T003', N'Theater 2', 'REGULAR', 0, N''),
    (N'A008', N'T004', N'Auditorium 1', 'REGULAR', 0, N''),
    (N'A009', N'T004', N'RealD 3D', 'THREE_D', 0, N''),
    (N'A010', N'T004', N'Auditorium 3', 'REGULAR', 0, N''),
    (N'A011', N'T005', N'Main Auditorium', 'THREE_D', 0, N''),
    (N'A012', N'T006', N'Fairbanks Lawn', '', 3000, N'Food truck row by the main gate'),
    (N'A013', N'T007', N'Screen 1', '', 0, N''),
    (N'A014', N'T007', N'Screen 2', '', 0, N'');

COMMIT TRANSACTION;
GO
