USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.theater_seat_price (theater_id, category, surcharge) VALUES
    (N'T001', 'BASIC', 0.00),
    (N'T001', 'ENHANCED', 3.00),
    (N'T001', 'LUXURY', 6.00),
    (N'T002', 'BASIC', 0.00),
    (N'T002', 'ENHANCED', 2.00),
    (N'T002', 'LUXURY', 5.00),
    (N'T003', 'BASIC', 0.00),
    (N'T003', 'ENHANCED', 0.00),
    (N'T003', 'LUXURY', 3.00),
    (N'T004', 'BASIC', 0.00),
    (N'T004', 'ENHANCED', 3.00),
    (N'T004', 'LUXURY', 6.00),
    (N'T005', 'BASIC', 0.00),
    (N'T005', 'ENHANCED', 2.00),
    (N'T005', 'LUXURY', 5.00);

COMMIT TRANSACTION;
GO
