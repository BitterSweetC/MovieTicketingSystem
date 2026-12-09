USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.theater_food_provider (theater_id, provider_id) VALUES
    (N'T001', N'FP001'),
    (N'T011', N'FP011'),
    (N'T021', N'FP021'),
    (N'T021', N'FP022'),
    (N'T025', N'FP027'),
    (N'T026', N'FP028'),
    (N'T037', N'FP040'),
    (N'T040', N'FP043');

COMMIT TRANSACTION;
GO
