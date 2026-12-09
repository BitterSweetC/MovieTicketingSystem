USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.theater_seat_price (theater_id, category, surcharge) VALUES
    (N'T001', 'BASIC', 0.00),
    (N'T001', 'ENHANCED', 3.00),
    (N'T001', 'LUXURY', 6.00),
    (N'T011', 'BASIC', 0.00),
    (N'T011', 'ENHANCED', 2.00),
    (N'T011', 'LUXURY', 5.00),
    (N'T021', 'BASIC', 0.00),
    (N'T021', 'ENHANCED', 0.00),
    (N'T021', 'LUXURY', 3.00),
    (N'T025', 'BASIC', 0.00),
    (N'T025', 'ENHANCED', 3.00),
    (N'T025', 'LUXURY', 6.00),
    (N'T026', 'BASIC', 0.00),
    (N'T026', 'ENHANCED', 2.00),
    (N'T026', 'LUXURY', 5.00);

COMMIT TRANSACTION;
GO
